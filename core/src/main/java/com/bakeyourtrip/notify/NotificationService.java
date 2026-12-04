package com.bakeyourtrip.notify;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.common.Times;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
class NotificationService {

    private static final Set<String> CHANNELS = Set.of("email", "sms", "whatsapp");
    private static final TypeReference<Map<String, Object>> PARAMS = new TypeReference<>() {
    };

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final BusinessClock clock;

    NotificationService(JdbcTemplate jdbc, ObjectMapper mapper, BusinessClock clock) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
    }

    NotificationView queue(NotificationController.NotificationRequest request) {
        if (request == null) {
            throw ApiException.badRequest("invalid_notification", "A request body is required");
        }
        String channel = request.channel() == null ? "" : request.channel().trim().toLowerCase();
        if (!CHANNELS.contains(channel)) {
            throw ApiException.badRequest("invalid_channel", "channel must be email, sms or whatsapp");
        }
        String to = request.to() == null ? "" : request.to().trim();
        if (to.isEmpty() || to.length() > 120) {
            throw ApiException.badRequest("invalid_recipient", "to is required and at most 120 characters");
        }
        String template = request.template() == null ? "" : request.template().trim();
        if (template.isEmpty() || template.length() > 30) {
            throw ApiException.badRequest("invalid_template", "template is required and at most 30 characters");
        }
        LocalDateTime now = clock.now();
        String params = json(request.params());
        Long id = jdbc.queryForObject(
                "INSERT INTO NOTIF_OUTBOX (CHNL, RCPT, TMPL_CD, PARAMS, STS, CRT_DT) VALUES (?, ?, ?, CAST(? AS jsonb), 'Q', ?) "
                        + "RETURNING NOTIF_ID",
                Long.class, channel, to, template, params, now);
        return new NotificationView(id, channel, to, template, request.params(), "Q", Times.iso(now));
    }

    Page<NotificationView> outbox(String channel, Integer page, Integer size) {
        Paging paging = Paging.of(page, size);
        String filter = channel == null || channel.isBlank() ? null : channel.trim().toLowerCase();
        String where = filter == null ? "" : " WHERE CHNL = ?";
        Object[] args = filter == null ? new Object[0] : new Object[] {filter};
        Long total = jdbc.queryForObject("SELECT count(*) FROM NOTIF_OUTBOX" + where, Long.class, args);
        Object[] pageArgs = java.util.Arrays.copyOf(args, args.length + 2);
        pageArgs[args.length] = paging.size();
        pageArgs[args.length + 1] = paging.offset();
        List<NotificationView> items = jdbc.query(
                "SELECT NOTIF_ID, CHNL, RCPT, TMPL_CD, PARAMS::text AS PARAMS, STS, CRT_DT FROM NOTIF_OUTBOX" + where
                        + " ORDER BY NOTIF_ID DESC LIMIT ? OFFSET ?",
                (rs, i) -> new NotificationView(rs.getLong("NOTIF_ID"), rs.getString("CHNL"), rs.getString("RCPT"),
                        rs.getString("TMPL_CD"), params(rs.getString("PARAMS")), rs.getString("STS").trim(),
                        Times.iso(rs.getObject("CRT_DT", LocalDateTime.class))),
                pageArgs);
        return paging.result(items, total == null ? 0 : total);
    }

    private String json(Map<String, Object> params) {
        try {
            return params == null ? null : mapper.writeValueAsString(params);
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("invalid_params", "params must be a JSON object");
        }
    }

    private Map<String, Object> params(String text) {
        try {
            return text == null ? null : mapper.readValue(text, PARAMS);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
