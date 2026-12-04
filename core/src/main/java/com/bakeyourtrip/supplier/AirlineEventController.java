package com.bakeyourtrip.supplier;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.webhook.Hmac;

/**
 * Flight events pushed by the airline hub: {@code {eventId, carrier, flightNo, depDate, statusCd, delayMin,
 * occurredAt}} signed with {@code X-Hub-Signature} (hex HMAC-SHA256 of the raw body). Events may repeat; the
 * latest per flight wins.
 */
@RestController
public class AirlineEventController {

    private static final Set<String> STATUSES = Set.of("ONT", "DLY", "CNX", "DIV");

    private final ObjectMapper mapper;
    private final FlightStatusService flights;
    private final String secret;

    public AirlineEventController(ObjectMapper mapper, FlightStatusService flights,
            @Value("${byt.hub.event-secret}") String secret) {
        this.mapper = mapper;
        this.flights = flights;
        this.secret = secret;
    }

    @PostMapping("/internal/airline-events")
    public Map<String, Object> receive(@RequestBody byte[] body,
            @RequestHeader(value = "X-Hub-Signature", required = false) String signature) {
        if (!Hmac.sameHex(Hmac.hex(secret, body), signature)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_signature", "The event signature is missing or does not match");
        }
        JsonNode json;
        try {
            json = mapper.readTree(body);
        } catch (IOException e) {
            throw ApiException.badRequest("invalid_event", "The event is not valid JSON");
        }
        String eventId = required(json, "eventId");
        String carrier = required(json, "carrier");
        String flightNo = required(json, "flightNo");
        String statusCd = required(json, "statusCd");
        if (!STATUSES.contains(statusCd)) {
            throw ApiException.badRequest("invalid_event", "statusCd must be one of ONT, DLY, CNX, DIV");
        }
        int delayMin = json.path("delayMin").asInt(0);
        LocalDate depDate;
        LocalDateTime occurredAt;
        try {
            depDate = LocalDate.parse(required(json, "depDate"));
            occurredAt = Times.parse(required(json, "occurredAt"));
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("invalid_event", "depDate or occurredAt is not a valid date");
        }
        FlightStatusService.Outcome outcome = flights.apply(carrier, flightNo, depDate, statusCd, delayMin, occurredAt);
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("eventId", eventId);
        answer.put("result", outcome.result().name());
        return answer;
    }

    private static String required(JsonNode json, String name) {
        JsonNode value = json.get(name);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw ApiException.badRequest("invalid_event", name + " is required");
        }
        return value.asText().trim();
    }
}
