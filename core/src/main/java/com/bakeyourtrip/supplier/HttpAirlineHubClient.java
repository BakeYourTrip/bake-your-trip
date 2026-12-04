package com.bakeyourtrip.supplier;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The airline hub over HTTP (Interface Contracts section 7). */
@Component
public class HttpAirlineHubClient implements AirlineHubClient {

    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String baseUrl;
    private final String key;
    private final Duration timeout;

    public HttpAirlineHubClient(@Value("${byt.hub.url}") String url,
            @Value("${byt.hub.key}") String key,
            @Value("${byt.hub.timeout-ms:15000}") long timeoutMs,
            ObjectMapper mapper) {
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.key = key;
        this.timeout = Duration.ofMillis(timeoutMs);
        this.mapper = mapper;
        this.http = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public FlightStatus flightStatus(String carrier, String flightNo, LocalDate date) {
        String path = "/hub/v1/flights/" + segment(carrier) + "/" + segment(flightNo) + "/" + date;
        JsonNode body = send(request(path).GET().build());
        String status = text(body, "statusCd", "status");
        if (status == null) {
            throw new HubUnavailableException("The hub answered a flight status request without a status");
        }
        return new FlightStatus(status, body.path("delayMin").asInt(0));
    }

    @Override
    public HubResult cancel(String carrier, String ticketNo, String segment) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("carrier", carrier);
        body.put("ticketNo", ticketNo);
        body.put("segment", segment);
        return result(post("/hub/v1/cancellations", body));
    }

    @Override
    public HubResult refund(String carrier, String ticketNo, long amountPaise) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("carrier", carrier);
        body.put("ticketNo", ticketNo);
        body.put("amountPaise", amountPaise);
        return result(post("/hub/v1/refunds", body));
    }

    @Override
    public HubResult reissue(String carrier, String ticketNo, String newFlightNo, LocalDate newDate) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("carrier", carrier);
        body.put("ticketNo", ticketNo);
        body.put("newFlightNo", newFlightNo);
        body.put("newDate", newDate.toString());
        return result(post("/hub/v1/reissues", body));
    }

    private JsonNode post(String path, Map<String, Object> body) {
        try {
            HttpRequest request = request(path)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();
            return send(request);
        } catch (IOException e) {
            throw new IllegalStateException("hub request is not serializable", e);
        }
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("X-Hub-Key", key)
                .header("Accept", "application/json");
    }

    private JsonNode send(HttpRequest request) {
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new HubUnavailableException("The hub could not be reached: " + e.getClass().getSimpleName(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HubUnavailableException("The call to the hub was interrupted", e);
        }
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return parse(response.body());
        }
        if (status >= 400 && status < 500) {
            JsonNode error = parse(response.body());
            String code = text(error, "code");
            String message = text(error, "message");
            throw new HubRejectedException(code != null ? code : "HTTP-" + status, message != null ? message : "The hub refused the request");
        }
        throw new HubUnavailableException("The hub answered HTTP " + status);
    }

    private JsonNode parse(String body) {
        if (body == null || body.isBlank()) {
            return mapper.createObjectNode();
        }
        try {
            return mapper.readTree(body);
        } catch (IOException e) {
            return mapper.createObjectNode();
        }
    }

    private static HubResult result(JsonNode body) {
        return new HubResult(text(body, "reference", "ref", "referenceNo"), text(body, "detail", "message"));
    }

    private static String text(JsonNode node, String... names) {
        for (String name : names) {
            JsonNode value = node.get(name);
            if (value != null && !value.isNull() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private static String segment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
