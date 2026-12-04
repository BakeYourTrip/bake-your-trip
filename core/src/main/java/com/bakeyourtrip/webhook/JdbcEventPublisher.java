package com.bakeyourtrip.webhook;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Times;

@Component
public class JdbcEventPublisher implements EventPublisher {

    private static final char[] CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final BusinessClock clock;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();

    public JdbcEventPublisher(JdbcTemplate jdbc, ObjectMapper mapper, BusinessClock clock, ApplicationEventPublisher events) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.clock = clock;
        this.events = events;
    }

    @Override
    public String publish(String type, String pnr, String corpCd, Map<String, Object> data) {
        String id = newId();
        var now = clock.now();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", id);
        payload.put("type", type);
        payload.put("occurredAt", Times.iso(now));
        payload.put("corpCd", corpCd);
        payload.put("pnr", pnr);
        payload.put("data", data == null ? Map.of() : data);
        String json;
        try {
            json = mapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("event payload is not serializable", e);
        }
        jdbc.update("INSERT INTO WEBHOOK_EVT (EVT_ID, EVT_TYP, PNR, CORP_CD, PAYLOAD, CRT_DT) VALUES (?, ?, ?, ?, ?::jsonb, ?)",
                id, type, pnr, corpCd, json, Timestamp.valueOf(now));
        WebhookEventStored stored = new WebhookEventStored(id);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.publishEvent(stored);
                }
            });
        } else {
            events.publishEvent(stored);
        }
        return id;
    }

    private String newId() {
        StringBuilder sb = new StringBuilder("evt_");
        for (int i = 0; i < 12; i++) {
            sb.append(CROCKFORD[random.nextInt(CROCKFORD.length)]);
        }
        return sb.toString();
    }
}
