package com.bakeyourtrip.webhook;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.bakeyourtrip.common.BusinessClock;

/**
 * Delivers stored events to webhook subscribers.
 *
 * <p>One shared queue feeds {@code byt.webhook.workers} threads, so events are delivered as fast as the workers
 * can send, in no particular order across PNRs or event types. A delivery counts only when the receiver answers 2xx
 * within the timeout; otherwise it is retried after 10 seconds, 1 minute, 5 minutes and 30 minutes and then
 * given up on. Events whose id hashes (CRC32) to a multiple of 20 have their first attempt sent twice, about
 * 300 ms apart. Every attempt is a {@code WEBHOOK_DLVRY} row: {@code D} delivered, {@code R} failed and waiting
 * for its retry, {@code F} failed with nothing further pending.
 */
@Component
public class WebhookDispatcher {

    private static final Logger LOG = LoggerFactory.getLogger(WebhookDispatcher.class);
    private static final int DUPLICATE_MODULUS = 20;
    private static final Duration STARTUP_LOOKBACK = Duration.ofHours(24);
    private static final Duration STARTUP_GRACE = Duration.ofSeconds(5);

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final BusinessClock clock;
    private final WebhookProperties props;
    private final HttpClient http;
    private final ThreadPoolExecutor pool;

    public WebhookDispatcher(JdbcTemplate jdbc, ObjectMapper mapper, BusinessClock clock, WebhookProperties props) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
        this.props = props;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(props.getTimeoutMs())).build();
        AtomicInteger counter = new AtomicInteger();
        ThreadFactory threads = runnable -> {
            Thread thread = new Thread(runnable, "webhook-worker-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        int workers = Math.max(1, props.getWorkers());
        this.pool = new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), threads);
    }

    @PreDestroy
    void stop() {
        pool.shutdownNow();
    }

    /** True for event ids whose first attempt is sent twice. */
    public static boolean sentTwice(String eventId) {
        CRC32 crc = new CRC32();
        crc.update(eventId.getBytes(StandardCharsets.UTF_8));
        return crc.getValue() % DUPLICATE_MODULUS == 0;
    }

    @EventListener
    public void on(WebhookEventStored stored) {
        enqueueEvent(stored.evtId());
    }

    /** Queues the first delivery attempt of an event to every active subscription that wants it. */
    public void enqueueEvent(String evtId) {
        pool.execute(() -> run(() -> fanOut(evtId)));
    }

    /** Events stored but never delivered (a restart between storing and sending) are queued again. */
    @EventListener(ApplicationReadyEvent.class)
    void requeueUndelivered() {
        try {
            var since = Timestamp.valueOf(clock.now().minus(STARTUP_LOOKBACK));
            var before = Timestamp.valueOf(clock.now().minus(STARTUP_GRACE));
            List<String> ids = jdbc.queryForList("""
                    SELECT DISTINCT e.EVT_ID FROM WEBHOOK_EVT e
                      JOIN WEBHOOK_SUB s ON s.ACTV_FLG = 'Y' AND s.CRT_DT <= e.CRT_DT
                           AND (',' || s.EVENTS || ',') LIKE ('%,' || e.EVT_TYP || ',%')
                     WHERE e.CRT_DT >= ? AND e.CRT_DT <= ?
                       AND NOT EXISTS (SELECT 1 FROM WEBHOOK_DLVRY d WHERE d.EVT_ID = e.EVT_ID AND d.SUB_ID = s.SUB_ID)
                    """, String.class, since, before);
            ids.forEach(this::enqueueEvent);
            if (!ids.isEmpty()) {
                LOG.info("queued undelivered events", kv("channel", "webhook"), kv("events", ids.size()));
            }
        } catch (RuntimeException e) {
            LOG.warn("could not look for undelivered events", e);
        }
    }

    /** Takes the retries that have fallen due, one claim per row so no retry runs twice. */
    @Scheduled(fixedDelayString = "${byt.webhook.retry-poll-ms:1000}")
    void pollRetries() {
        List<Map<String, Object>> due;
        try {
            due = jdbc.queryForList("""
                    UPDATE WEBHOOK_DLVRY SET STS = 'F', NEXT_TRY = NULL
                     WHERE DLVRY_ID IN (SELECT DLVRY_ID FROM WEBHOOK_DLVRY
                                         WHERE STS = 'R' AND NEXT_TRY <= ?
                                         ORDER BY NEXT_TRY LIMIT 200 FOR UPDATE SKIP LOCKED)
                    RETURNING EVT_ID, SUB_ID, ATTEMPT
                    """, Timestamp.valueOf(clock.now()));
        } catch (RuntimeException e) {
            LOG.warn("could not read due webhook retries", e);
            return;
        }
        for (Map<String, Object> row : due) {
            String evtId = (String) row.get("EVT_ID");
            String subId = (String) row.get("SUB_ID");
            int next = ((Number) row.get("ATTEMPT")).intValue() + 1;
            pool.execute(() -> run(() -> attempt(evtId, subId, next)));
        }
    }

    private void run(Runnable work) {
        MDC.put("channel", "webhook");
        try {
            work.run();
        } catch (RuntimeException e) {
            LOG.error("webhook delivery failed unexpectedly", e);
        } finally {
            MDC.remove("channel");
        }
    }

    private void fanOut(String evtId) {
        List<String> types = jdbc.queryForList("SELECT EVT_TYP FROM WEBHOOK_EVT WHERE EVT_ID = ?", String.class, evtId);
        if (types.isEmpty()) {
            return;
        }
        String type = types.get(0);
        List<Map<String, Object>> subs = jdbc.queryForList("SELECT SUB_ID, EVENTS FROM WEBHOOK_SUB WHERE ACTV_FLG = 'Y'");
        for (Map<String, Object> sub : subs) {
            boolean wanted = Arrays.stream(((String) sub.get("EVENTS")).split(",")).map(String::trim).anyMatch(type::equals);
            if (wanted) {
                String subId = (String) sub.get("SUB_ID");
                pool.execute(() -> run(() -> attempt(evtId, subId, 1)));
            }
        }
    }

    /** Visible for tests: makes delivery attempt number {@code attemptNo} now, on the calling thread. */
    void attempt(String evtId, String subId, int attemptNo) {
        List<Map<String, Object>> events = jdbc.queryForList(
                "SELECT EVT_TYP, PAYLOAD::text AS PAYLOAD FROM WEBHOOK_EVT WHERE EVT_ID = ?", evtId);
        List<Map<String, Object>> subs = jdbc.queryForList(
                "SELECT URL, SECRET FROM WEBHOOK_SUB WHERE SUB_ID = ? AND ACTV_FLG = 'Y'", subId);
        if (events.isEmpty() || subs.isEmpty()) {
            return;
        }
        String type = (String) events.get(0).get("EVT_TYP");
        String url = (String) subs.get(0).get("URL");
        String secret = (String) subs.get(0).get("SECRET");
        String body = body((String) events.get(0).get("PAYLOAD"));

        Outcome first = send(evtId, type, url, secret, body);
        Outcome second = null;
        if (attemptNo == 1 && sentTwice(evtId)) {
            sleep(props.getDuplicateDelayMs());
            second = send(evtId, type, url, secret, body);
        }
        boolean delivered = first.ok() || (second != null && second.ok());

        List<Duration> delays = props.getRetryDelays();
        if (delivered) {
            record(evtId, subId, attemptNo, first, first.ok() ? "D" : "F", null);
        } else if (attemptNo <= delays.size()) {
            record(evtId, subId, attemptNo, first, "R", clock.now().plus(delays.get(attemptNo - 1)));
        } else {
            record(evtId, subId, attemptNo, first, "F", null);
        }
        if (second != null) {
            record(evtId, subId, attemptNo, second, second.ok() ? "D" : "F", null);
        }
        LOG.info("webhook attempt", kv("event_id", evtId), kv("subscription", subId), kv("attempt", attemptNo),
                kv("delivered", delivered), kv("http_status", first.status()), kv("duration_ms", first.millis()));
    }

    private record Outcome(Integer status, int millis, boolean ok) {
    }

    private Outcome send(String evtId, String type, String url, String secret, String body) {
        long timestamp = System.currentTimeMillis() / 1000;
        long started = System.nanoTime();
        Integer status = null;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(props.getTimeoutMs()))
                    .header("Content-Type", "application/json")
                    .header("X-BYT-Event-Id", evtId)
                    .header("X-BYT-Event-Type", type)
                    .header("X-BYT-Signature", "t=" + timestamp + ",v1=" + Hmac.webhook(secret, timestamp, body))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
            status = response.statusCode();
        } catch (java.io.IOException | IllegalArgumentException e) {
            LOG.debug("webhook receiver did not answer: {}", e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        int millis = (int) ((System.nanoTime() - started) / 1_000_000);
        boolean ok = status != null && status >= 200 && status < 300 && millis <= props.getTimeoutMs();
        return new Outcome(status, millis, ok);
    }

    private void record(String evtId, String subId, int attemptNo, Outcome outcome, String sts, java.time.LocalDateTime nextTry) {
        jdbc.update("""
                INSERT INTO WEBHOOK_DLVRY (EVT_ID, SUB_ID, ATTEMPT, HTTP_STS, DUR_MS, STS, NEXT_TRY, CRT_DT)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, evtId, subId, attemptNo, outcome.status(), outcome.millis(), sts,
                nextTry == null ? null : Timestamp.valueOf(nextTry), Timestamp.valueOf(clock.now()));
    }

    /** The payload as stored, in the documented field order. */
    private String body(String stored) {
        try {
            JsonNode json = mapper.readTree(stored);
            Map<String, Object> ordered = new LinkedHashMap<>();
            for (String name : List.of("id", "type", "occurredAt", "corpCd", "pnr", "data")) {
                ordered.put(name, json.get(name));
            }
            return mapper.writeValueAsString(ordered);
        } catch (JsonProcessingException e) {
            return stored;
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
