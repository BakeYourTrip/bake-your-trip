package com.bakeyourtrip.askbyt;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Forwards a question to the external assistant (the Desk) with the signed-in user's own bearer token. */
@Component
class DeskClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final ObjectMapper mapper;

    DeskClient(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** The assistant failed: any status other than 200, a timeout, an unreadable or empty answer. */
    static class DeskException extends Exception {
        DeskException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * @return the answer text of {@code 200 {"answer": "..."}}
     */
    String ask(String baseUrl, String authorization, String question, String sessionId, String pnr, long timeoutMs)
            throws DeskException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("question", question);
        if (sessionId != null && !sessionId.isBlank()) {
            body.put("sessionId", sessionId);
        }
        if (pnr != null && !pnr.isBlank()) {
            body.put("pnr", pnr);
        }
        body.put("channel", "web");
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(stripSlash(baseUrl) + "/ask"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            if (authorization != null && !authorization.isBlank()) {
                builder.header("Authorization", authorization);
            }
            HttpRequest request = builder.build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new DeskException("desk answered HTTP " + response.statusCode(), null);
            }
            JsonNode answer = mapper.readTree(response.body()).path("answer");
            if (!answer.isTextual() || answer.asText().isBlank()) {
                throw new DeskException("desk answer is empty", null);
            }
            return answer.asText();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DeskException("desk call interrupted", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new DeskException("desk call failed: " + e.getClass().getSimpleName(), e);
        }
    }

    private static String stripSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
