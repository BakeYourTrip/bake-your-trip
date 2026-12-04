package com.bakeyourtrip.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.bakeyourtrip.testsupport.AbstractDbTest;
import com.bakeyourtrip.testsupport.EventCapture;

class EventPublisherTest extends AbstractDbTest {

    @Autowired
    EventPublisher publisher;
    @Autowired
    EventCapture capture;
    @Autowired
    PlatformTransactionManager tx;
    @Autowired
    ObjectMapper mapper;

    @BeforeEach
    @AfterEach
    void clean() {
        capture.clear();
        jdbc.update("DELETE FROM WEBHOOK_EVT");
    }

    @Test
    void storesTheEventWithItsPayload() throws Exception {
        String id = publisher.publish(EventTypes.FLIGHT_DISRUPTED, "K7Q2ZP", "MRDN",
                Map.of("carrier", "Z1", "flightNo", "Z1 412", "statusCd", "CNX", "segIds", List.of(550901)));
        assertTrue(id.matches("evt_[0-9A-HJKMNP-TV-Z]{12}"), id);

        Map<String, Object> row = jdbc.queryForMap("SELECT EVT_TYP, PNR, CORP_CD, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE EVT_ID = ?", id);
        assertEquals("flight.disrupted", row.get("evt_typ"));
        assertEquals("K7Q2ZP", row.get("pnr"));
        assertEquals("MRDN", row.get("corp_cd"));
        JsonNode payload = mapper.readTree((String) row.get("payload"));
        assertEquals(id, payload.get("id").asText());
        assertEquals("flight.disrupted", payload.get("type").asText());
        assertTrue(payload.get("occurredAt").asText().endsWith("+05:30"));
        assertEquals("MRDN", payload.get("corpCd").asText());
        assertEquals("K7Q2ZP", payload.get("pnr").asText());
        assertEquals("CNX", payload.get("data").get("statusCd").asText());
        assertEquals(550901, payload.get("data").get("segIds").get(0).asInt());
    }

    @Test
    void consumerBookingsHaveNoCompany() throws Exception {
        String id = publisher.publish(EventTypes.BOOKING_UPDATED, "B8N4VF", null, Map.of("status", "XX"));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE EVT_ID = ? AND CORP_CD IS NULL", Integer.class, id));
        JsonNode payload = mapper.readTree(jdbc.queryForObject("SELECT PAYLOAD::text FROM WEBHOOK_EVT WHERE EVT_ID = ?", String.class, id));
        assertTrue(payload.get("corpCd").isNull());
    }

    @Test
    void announcesTheEventOnlyAfterTheTransactionCommits() {
        TransactionTemplate template = new TransactionTemplate(tx);
        String id = template.execute(status -> {
            String evt = publisher.publish(EventTypes.BOOKING_UPDATED, "K7Q2ZP", "MRDN", Map.of("status", "XX"));
            assertTrue(capture.stored().isEmpty(), "not announced before commit");
            return evt;
        });
        assertEquals(List.of(id), capture.stored());
    }

    @Test
    void aRolledBackTransactionLeavesNoEventBehind() {
        TransactionTemplate template = new TransactionTemplate(tx);
        template.execute(status -> {
            publisher.publish(EventTypes.BOOKING_UPDATED, "K7Q2ZP", "MRDN", Map.of());
            status.setRollbackOnly();
            return null;
        });
        assertTrue(capture.stored().isEmpty());
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT", Integer.class));
    }

    @Test
    void outsideATransactionTheEventIsAnnouncedAtOnce() {
        String id = publisher.publish(EventTypes.REFUND_STATUS_CHANGED, "K7Q2ZP", "MRDN", Map.of("status", "D"));
        assertEquals(List.of(id), capture.stored());
    }
}
