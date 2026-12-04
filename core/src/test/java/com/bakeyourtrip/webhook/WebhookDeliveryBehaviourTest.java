package com.bakeyourtrip.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.bakeyourtrip.testsupport.AbstractDbTest;

/**
 * Delivery as it works today: at least once, duplicated for some ids, slow receivers see events again, no ordering
 * across events and no rate limit. The test configuration shortens the retry delays to one second.
 */
class WebhookDeliveryBehaviourTest extends AbstractDbTest {

    record Received(String eventId, String type, String signature, String body, Instant at) {
    }

    @Autowired
    EventPublisher publisher;
    @Autowired
    WebhookDispatcher dispatcher;
    @Autowired
    ObjectMapper mapper;

    private HttpServer receiver;
    private final ConcurrentLinkedQueue<Received> received = new ConcurrentLinkedQueue<>();
    private volatile IntConsumer behaviour = n -> {
    };
    private volatile int status = 200;
    private final AtomicInteger calls = new AtomicInteger();

    @BeforeEach
    void startReceiver() throws IOException {
        clean();
        receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        receiver.setExecutor(Executors.newCachedThreadPool());
        receiver.createContext("/hooks/byt", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            received.add(new Received(exchange.getRequestHeaders().getFirst("X-BYT-Event-Id"), exchange.getRequestHeaders().getFirst("X-BYT-Event-Type"),
                    exchange.getRequestHeaders().getFirst("X-BYT-Signature"), body, Instant.now()));
            int n = calls.incrementAndGet();
            behaviour.accept(n);
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        receiver.start();
    }

    @AfterEach
    void stopReceiver() {
        receiver.stop(0);
        clean();
    }

    private void clean() {
        jdbc.update("DELETE FROM WEBHOOK_DLVRY");
        jdbc.update("DELETE FROM WEBHOOK_EVT");
        jdbc.update("DELETE FROM WEBHOOK_SUB");
    }

    private String url() {
        return "http://127.0.0.1:" + receiver.getAddress().getPort() + "/hooks/byt";
    }

    private String subscribe(String secret, String events, boolean active) {
        String id = "sub_T" + System.nanoTime() % 100_000_000_000L;
        jdbc.update("INSERT INTO WEBHOOK_SUB (SUB_ID, URL, EVENTS, SECRET, OWNER, ACTV_FLG, CRT_DT) VALUES (?, ?, ?, ?, 'test', ?, ?)",
                id, url(), events, secret, active ? "Y" : "N", Timestamp.from(Instant.now().minusSeconds(60)));
        return id;
    }

    /** An event stored with an id that is (or is not) one of the one-in-twenty sent twice. */
    private String storeEvent(boolean twice, int index) {
        for (int i = 0; ; i++) {
            String id = "evt_B" + String.format("%03d%08d", index, i);
            if (WebhookDispatcher.sentTwice(id) == twice) {
                jdbc.update("INSERT INTO WEBHOOK_EVT (EVT_ID, EVT_TYP, PNR, CORP_CD, PAYLOAD, CRT_DT) VALUES (?, 'flight.disrupted', 'K7Q2ZP', 'MRDN', ?::jsonb, now())",
                        id, "{\"id\":\"" + id + "\",\"type\":\"flight.disrupted\",\"occurredAt\":\"2026-12-04T05:40:00+05:30\",\"corpCd\":\"MRDN\",\"pnr\":\"K7Q2ZP\",\"data\":{\"carrier\":\"Z1\"}}");
                return id;
            }
        }
    }

    private void await(java.util.function.BooleanSupplier condition, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
    }

    private List<Map<String, Object>> deliveries(String evtId) {
        return jdbc.queryForList("SELECT ATTEMPT, HTTP_STS, DUR_MS, STS, NEXT_TRY FROM WEBHOOK_DLVRY WHERE EVT_ID = ? ORDER BY DLVRY_ID", evtId);
    }

    @Test
    void deliversTheDocumentedBodyHeadersAndSignature() throws Exception {
        subscribe("shh-secret", "flight.disrupted", true);
        Map<String, Object> data = Map.of("carrier", "Z1", "flightNo", "Z1 412", "statusCd", "CNX", "delayMin", 0, "segIds", List.of(550901));

        String id = publisher.publish(EventTypes.FLIGHT_DISRUPTED, "K7Q2ZP", "MRDN", data);
        await(() -> received.stream().anyMatch(r -> id.equals(r.eventId())), Duration.ofSeconds(5));

        Received r = received.stream().filter(x -> id.equals(x.eventId())).findFirst().orElseThrow();
        assertEquals("flight.disrupted", r.type());
        JsonNode body = mapper.readTree(r.body());
        assertEquals(List.of("id", "type", "occurredAt", "corpCd", "pnr", "data"), body.properties().stream().map(Map.Entry::getKey).toList());
        assertEquals(id, body.get("id").asText());
        assertEquals("MRDN", body.get("corpCd").asText());
        assertEquals("K7Q2ZP", body.get("pnr").asText());
        assertEquals("Z1 412", body.get("data").get("flightNo").asText());
        assertTrue(body.get("occurredAt").asText().endsWith("+05:30"));

        String[] parts = r.signature().split(",");
        assertEquals(2, parts.length);
        long t = Long.parseLong(parts[0].substring("t=".length()));
        assertTrue(Math.abs(Instant.now().getEpochSecond() - t) < 300);
        assertEquals(Hmac.hex("shh-secret", (t + "." + r.body()).getBytes(StandardCharsets.UTF_8)), parts[1].substring("v1=".length()));

        await(() -> deliveries(id).stream().anyMatch(d -> "D".equals(((String) d.get("sts")).trim())), Duration.ofSeconds(3));
        Map<String, Object> row = deliveries(id).get(0);
        assertEquals("D", ((String) row.get("sts")).trim());
        assertEquals(1, ((Number) row.get("attempt")).intValue());
        assertEquals(200, ((Number) row.get("http_sts")).intValue());
        assertEquals(null, row.get("next_try"));
    }

    @Test
    void onlyActiveSubscriptionsThatListTheTypeReceiveIt() throws Exception {
        subscribe("a", "flight.disrupted", true);
        subscribe("b", "refund.status_changed", true);
        subscribe("c", "booking.updated,flight.disrupted", false);

        String id = publisher.publish(EventTypes.FLIGHT_DISRUPTED, "K7Q2ZP", "MRDN", Map.of("statusCd", "CNX"));
        await(() -> !received.isEmpty(), Duration.ofSeconds(5));
        Thread.sleep(500);

        assertEquals(1, received.stream().filter(r -> id.equals(r.eventId())).count());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_DLVRY WHERE EVT_ID = ?", Integer.class, id));
    }

    @Test
    void anEventWhoseIdHashesToAMultipleOfTwentyArrivesTwice() throws Exception {
        subscribe("s", "flight.disrupted", true);
        String twice = storeEvent(true, 1);
        String once = storeEvent(false, 2);

        dispatcher.enqueueEvent(twice);
        dispatcher.enqueueEvent(once);
        await(() -> received.stream().filter(r -> twice.equals(r.eventId())).count() >= 2, Duration.ofSeconds(5));
        Thread.sleep(500);

        List<Received> first = received.stream().filter(r -> twice.equals(r.eventId())).sorted(java.util.Comparator.comparing(Received::at)).toList();
        assertEquals(2, first.size());
        assertTrue(Duration.between(first.get(0).at(), first.get(1).at()).toMillis() >= 90);
        assertEquals(1, received.stream().filter(r -> once.equals(r.eventId())).count());
        assertEquals(List.of("D", "D"), deliveries(twice).stream().map(d -> ((String) d.get("sts")).trim()).toList());
        assertEquals(List.of(1, 1), deliveries(twice).stream().map(d -> ((Number) d.get("attempt")).intValue()).toList());
    }

    @Test
    void aReceiverThatAnswersAfterTwoSecondsIsTreatedAsTimedOutAndSeesTheEventAgain() throws Exception {
        subscribe("s", "flight.disrupted", true);
        String id = storeEvent(false, 3);
        behaviour = n -> {
            if (n == 1) {
                try {
                    Thread.sleep(2500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };

        dispatcher.enqueueEvent(id);
        await(() -> deliveries(id).stream().anyMatch(d -> "D".equals(((String) d.get("sts")).trim())), Duration.ofSeconds(10));

        List<Map<String, Object>> rows = deliveries(id);
        assertEquals(2, rows.size(), rows.toString());
        assertEquals(1, ((Number) rows.get(0).get("attempt")).intValue());
        assertEquals(null, rows.get(0).get("http_sts"), "no answer within the timeout");
        assertTrue(((Number) rows.get(0).get("dur_ms")).intValue() >= 1900);
        assertNotEquals("D", ((String) rows.get(0).get("sts")).trim());
        assertEquals(2, ((Number) rows.get(1).get("attempt")).intValue());
        assertEquals("D", ((String) rows.get(1).get("sts")).trim());
        assertEquals(2, received.stream().filter(r -> id.equals(r.eventId())).count(), "the receiver processed it twice");
    }

    @Test
    void aFailingReceiverGetsFiveAttemptsAndThenTheDeliveryIsGivenUp() throws Exception {
        subscribe("s", "flight.disrupted", true);
        String id = storeEvent(false, 4);
        status = 500;

        dispatcher.enqueueEvent(id);
        await(() -> deliveries(id).size() >= 5 && deliveries(id).stream().noneMatch(d -> "R".equals(((String) d.get("sts")).trim())), Duration.ofSeconds(20));
        Thread.sleep(1500);

        List<Map<String, Object>> rows = deliveries(id);
        assertEquals(5, rows.size(), rows.toString());
        assertEquals(List.of(1, 2, 3, 4, 5), rows.stream().map(d -> ((Number) d.get("attempt")).intValue()).toList());
        assertEquals(Set.of("F"), new HashSet<>(rows.stream().map(d -> ((String) d.get("sts")).trim()).toList()));
        assertTrue(rows.stream().allMatch(d -> ((Number) d.get("http_sts")).intValue() == 500));
        assertTrue(rows.stream().allMatch(d -> d.get("next_try") == null));
        assertEquals(5, received.size());
    }

    @Test
    void aFailedAttemptWaitsForItsRetryInTheDatabase() throws Exception {
        subscribe("s", "flight.disrupted", true);
        String id = storeEvent(false, 5);
        status = 503;

        dispatcher.attempt(id, jdbc.queryForObject("SELECT SUB_ID FROM WEBHOOK_SUB", String.class), 1);

        Map<String, Object> row = deliveries(id).get(0);
        assertEquals("R", ((String) row.get("sts")).trim());
        assertEquals(503, ((Number) row.get("http_sts")).intValue());
        assertTrue(row.get("next_try") != null);
    }

    @Test
    void aBurstIsForwardedWithoutThrottlingOrOrdering() throws Exception {
        subscribe("s", "flight.disrupted", true);
        int events = 60;
        for (int i = 0; i < events; i++) {
            publisher.publish(EventTypes.FLIGHT_DISRUPTED, "K7Q2ZP", "MRDN", Map.of("n", i));
        }
        await(() -> received.stream().map(Received::eventId).distinct().count() >= events, Duration.ofSeconds(10));

        assertEquals(events, received.stream().map(Received::eventId).distinct().count());
        long millis = Duration.between(received.stream().map(Received::at).min(java.util.Comparator.naturalOrder()).orElseThrow(),
                received.stream().map(Received::at).max(java.util.Comparator.naturalOrder()).orElseThrow()).toMillis();
        assertTrue(millis < 5000, "all deliveries within " + millis + " ms");
        assertFalse(received.isEmpty());
    }

    @Test
    void theDefaultsAreTheDocumentedOnes() {
        WebhookProperties defaults = new WebhookProperties();
        assertEquals(4, defaults.getWorkers());
        assertEquals(2000, defaults.getTimeoutMs());
        assertEquals(List.of(Duration.ofSeconds(10), Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(30)), defaults.getRetryDelays());
        assertEquals(300, defaults.getDuplicateDelayMs());
    }

    @Test
    void aboutOneEventIdInTwentyIsSentTwice() {
        int twice = 0;
        for (int i = 0; i < 20_000; i++) {
            if (WebhookDispatcher.sentTwice("evt_" + i)) {
                twice++;
            }
        }
        assertTrue(twice > 800 && twice < 1200, "got " + twice);
    }
}
