package com.bakeyourtrip.webhook;

import java.net.URI;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.security.Caller;

/** Webhook subscriptions: integrations register where events are delivered. Integration role only. */
@RestController
@RequestMapping("/api/v2/webhooks/subscriptions")
@PreAuthorize("hasRole('integration')")
public class WebhookSubscriptionController {

    private static final char[] CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();

    public record SubscriptionRequest(String url, List<String> events, String secret) {
    }

    private final JdbcTemplate jdbc;
    private final BusinessClock clock;
    private final SecureRandom random = new SecureRandom();

    public WebhookSubscriptionController(JdbcTemplate jdbc, BusinessClock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody SubscriptionRequest request) {
        if (request == null || request.url() == null || request.url().isBlank()) {
            throw ApiException.badRequest("invalid_subscription", "url is required");
        }
        String url = request.url().trim();
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (uri.getHost() == null || scheme == null || !(scheme.equals("http") || scheme.equals("https"))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("invalid_subscription", "url must be an absolute http or https address");
        }
        if (request.events() == null || request.events().isEmpty()) {
            throw ApiException.badRequest("invalid_subscription", "events must list at least one event type");
        }
        Set<String> events = new LinkedHashSet<>();
        for (String event : request.events()) {
            String type = event == null ? "" : event.trim();
            if (!EventTypes.ALL.contains(type)) {
                throw ApiException.badRequest("invalid_subscription", "unknown event type: " + type);
            }
            events.add(type);
        }
        String secret = request.secret() == null || request.secret().isBlank() ? newSecret() : request.secret();
        String id = newId();
        var now = clock.now();
        jdbc.update("INSERT INTO WEBHOOK_SUB (SUB_ID, URL, EVENTS, SECRET, OWNER, ACTV_FLG, CRT_DT) VALUES (?, ?, ?, ?, ?, 'Y', ?)",
                id, url, String.join(",", events), secret, Caller.current().principalName(), Timestamp.valueOf(now));
        Map<String, Object> body = view(id, url, String.join(",", events), Caller.current().principalName(), true, now);
        body.put("secret", secret);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping
    public Page<Map<String, Object>> list(@RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
        Paging paging = Paging.of(page, size);
        long total = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_SUB WHERE ACTV_FLG = 'Y'", Long.class);
        List<Map<String, Object>> items = jdbc.query("""
                SELECT SUB_ID, URL, EVENTS, OWNER, ACTV_FLG, CRT_DT FROM WEBHOOK_SUB WHERE ACTV_FLG = 'Y'
                 ORDER BY CRT_DT DESC, SUB_ID LIMIT ? OFFSET ?
                """, (rs, i) -> view(rs.getString("SUB_ID"), rs.getString("URL"), rs.getString("EVENTS"), rs.getString("OWNER"),
                "Y".equals(rs.getString("ACTV_FLG").trim()), rs.getTimestamp("CRT_DT").toLocalDateTime()),
                paging.size(), paging.offset());
        return paging.result(items, total);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        int updated = jdbc.update("UPDATE WEBHOOK_SUB SET ACTV_FLG = 'N' WHERE SUB_ID = ? AND ACTV_FLG = 'Y'", id);
        if (updated == 0) {
            throw ApiException.notFound("Subscription not found");
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/deliveries")
    public Page<Map<String, Object>> deliveries(@PathVariable String id, @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Long known = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_SUB WHERE SUB_ID = ?", Long.class, id);
        if (known == null || known == 0) {
            throw ApiException.notFound("Subscription not found");
        }
        Paging paging = Paging.of(page, size);
        long total = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_DLVRY WHERE SUB_ID = ?", Long.class, id);
        List<Map<String, Object>> items = jdbc.query("""
                SELECT d.DLVRY_ID, d.EVT_ID, e.EVT_TYP, d.ATTEMPT, d.HTTP_STS, d.DUR_MS, d.STS, d.NEXT_TRY, d.CRT_DT
                  FROM WEBHOOK_DLVRY d LEFT JOIN WEBHOOK_EVT e ON e.EVT_ID = d.EVT_ID
                 WHERE d.SUB_ID = ? ORDER BY d.DLVRY_ID DESC LIMIT ? OFFSET ?
                """, (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getLong("DLVRY_ID"));
                    row.put("eventId", rs.getString("EVT_ID"));
                    row.put("eventType", rs.getString("EVT_TYP"));
                    row.put("attempt", rs.getInt("ATTEMPT"));
                    int http = rs.getInt("HTTP_STS");
                    row.put("httpStatus", rs.wasNull() ? null : http);
                    int millis = rs.getInt("DUR_MS");
                    row.put("durationMs", rs.wasNull() ? null : millis);
                    row.put("status", rs.getString("STS").trim());
                    Timestamp next = rs.getTimestamp("NEXT_TRY");
                    row.put("nextTry", next == null ? null : Times.iso(next.toLocalDateTime()));
                    row.put("createdAt", Times.iso(rs.getTimestamp("CRT_DT").toLocalDateTime()));
                    return row;
                }, id, paging.size(), paging.offset());
        return paging.result(items, total);
    }

    private static Map<String, Object> view(String id, String url, String events, String owner, boolean active, java.time.LocalDateTime created) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", id);
        view.put("url", url);
        view.put("events", List.of(events.split(",")));
        view.put("owner", owner);
        view.put("active", active);
        view.put("createdAt", Times.iso(created));
        return view;
    }

    private String newId() {
        StringBuilder sb = new StringBuilder("sub_");
        for (int i = 0; i < 12; i++) {
            sb.append(CROCKFORD[random.nextInt(CROCKFORD.length)]);
        }
        return sb.toString();
    }

    private String newSecret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
