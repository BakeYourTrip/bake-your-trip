package com.bakeyourtrip.supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.supplier.HubFixtures.Seg;
import com.bakeyourtrip.testsupport.AbstractDbTest;
import com.bakeyourtrip.webhook.Hmac;

@Transactional
class AirlineEventTest extends AbstractDbTest {

    private static final LocalDateTime DEPARTURE = LocalDateTime.of(2026, 12, 10, 7, 10);

    @Autowired
    MockMvc mvc;
    @Value("${byt.hub.event-secret}")
    String secret;

    private String event(String id, String flightNo, String statusCd, int delayMin, String occurredAt) {
        return "{\"eventId\":\"" + id + "\",\"carrier\":\"Z1\",\"flightNo\":\"" + flightNo + "\",\"depDate\":\"2026-12-10\",\"statusCd\":\""
                + statusCd + "\",\"delayMin\":" + delayMin + ",\"occurredAt\":\"" + occurredAt + "\"}";
    }

    private org.springframework.test.web.servlet.ResultActions send(String body) throws Exception {
        return mvc.perform(post("/internal/airline-events").contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature", Hmac.hex(secret, body.getBytes(StandardCharsets.UTF_8))).content(body));
    }

    private String result(String body) throws Exception {
        String json = send(body).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(json, "$.result");
    }

    private Set<String> eventTypes(String pnr) {
        return new TreeSet<>(jdbc.queryForList("SELECT EVT_TYP FROM WEBHOOK_EVT WHERE PNR = ?", String.class, pnr));
    }

    private String segmentStatus(long segId) {
        return jdbc.queryForObject("SELECT SEG_STAT_CD FROM BKG_SEG WHERE SEG_ID = ?", String.class, segId).trim();
    }

    private String bookingStatus(long bookingId) {
        return jdbc.queryForObject("SELECT BKG_STAT_CD FROM BKG_HDR WHERE BKG_ID = ?", String.class, bookingId).trim();
    }

    @Test
    void rejectsEventsWithoutAValidSignature() throws Exception {
        String body = event("e1", "Z1 412", "CNX", 0, "2026-12-10T05:40:00+05:30");

        mvc.perform(post("/internal/airline-events").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/internal/airline-events").contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature", Hmac.hex("another-secret", body.getBytes(StandardCharsets.UTF_8))).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("invalid_signature"));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = DATE '2026-12-10'", Integer.class));
    }

    @Test
    void rejectsAMalformedSignedEvent() throws Exception {
        send("{\"eventId\":\"e1\",\"carrier\":\"Z1\"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_event"));
        send(event("e1", "Z1 412", "XYZ", 0, "2026-12-10T05:40:00+05:30")).andExpect(status().isBadRequest());
        send("not json").andExpect(status().isBadRequest());
    }

    @Test
    void aCancelledFlightMakesItsSegmentsAndBookingUnable() throws Exception {
        HubFixtures.booking(jdbc, 9_100_010, "HUB010", "MRDN", "HK", List.of(new Seg(9_100_011, 1, "Z1", "Z1 412", DEPARTURE, "HK")));
        HubFixtures.booking(jdbc, 9_100_020, "HUB020", null, "HK", List.of(new Seg(9_100_021, 1, "Z1", "Z1 412", DEPARTURE, "HK")));

        assertEquals("APPLIED", result(event("e1", "Z1 412", "CNX", 0, "2026-12-10T05:40:00+05:30")));

        assertEquals("UN", segmentStatus(9_100_011));
        assertEquals("UN", bookingStatus(9_100_010));
        assertEquals("UN", bookingStatus(9_100_020));
        assertEquals(Set.of("booking.updated", "flight.disrupted"), eventTypes("HUB010"));
        Map<String, Object> disrupted = jdbc.queryForMap("SELECT CORP_CD, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE PNR = 'HUB010' AND EVT_TYP = 'flight.disrupted'");
        assertEquals("MRDN", disrupted.get("corp_cd"));
        assertTrue(((String) disrupted.get("payload")).contains("\"statusCd\": \"CNX\""), (String) disrupted.get("payload"));
        assertTrue(((String) disrupted.get("payload")).contains("9100011"));
        assertEquals(null, jdbc.queryForObject("SELECT CORP_CD FROM WEBHOOK_EVT WHERE PNR = 'HUB020' AND EVT_TYP = 'booking.updated'", String.class));
        assertEquals("CNX", jdbc.queryForObject("SELECT STS_CD FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = DATE '2026-12-10'", String.class).trim());
    }

    @Test
    void oneCancelledSegmentLeavesTheOtherBookingStatus() throws Exception {
        HubFixtures.booking(jdbc, 9_100_030, "HUB030", "CRST", "HK", List.of(
                new Seg(9_100_031, 1, "Z1", "Z1 412", DEPARTURE, "HK"),
                new Seg(9_100_032, 2, "Z1", "Z1 417", DEPARTURE.plusDays(4), "HK")));

        result(event("e1", "Z1 412", "CNX", 0, "2026-12-10T05:40:00+05:30"));

        assertEquals("UN", segmentStatus(9_100_031));
        assertEquals("HK", segmentStatus(9_100_032));
        assertEquals("HK", bookingStatus(9_100_030));
    }

    @Test
    void aLongDelayIsAScheduleChangeAndAShortOneIsOnlyAnnounced() throws Exception {
        HubFixtures.booking(jdbc, 9_100_040, "HUB040", "VNTG", "HK", List.of(new Seg(9_100_041, 1, "Z1", "Z1 412", DEPARTURE, "HK")));

        assertEquals("APPLIED", result(event("e1", "Z1 412", "DLY", 30, "2026-12-10T05:00:00+05:30")));
        assertEquals("HK", segmentStatus(9_100_041));
        assertEquals(Set.of("flight.disrupted"), eventTypes("HUB040"));

        assertEquals("APPLIED", result(event("e2", "Z1 412", "DLY", 120, "2026-12-10T05:30:00+05:30")));
        assertEquals("TK", segmentStatus(9_100_041));
        assertEquals("TK", bookingStatus(9_100_040));
        assertEquals(Set.of("booking.updated", "flight.disrupted"), eventTypes("HUB040"));
    }

    @Test
    void aRepeatedEventChangesNothingAndEmitsNothingMore() throws Exception {
        HubFixtures.booking(jdbc, 9_100_050, "HUB050", "MRDN", "HK", List.of(new Seg(9_100_051, 1, "Z1", "Z1 412", DEPARTURE, "HK")));
        String body = event("e1", "Z1 412", "CNX", 0, "2026-12-10T05:40:00+05:30");

        assertEquals("APPLIED", result(body));
        int emitted = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB050'", Integer.class);
        assertEquals("STALE", result(body));
        assertEquals("STALE", result(body));

        assertEquals(emitted, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB050'", Integer.class));
    }

    @Test
    void theLatestEventPerFlightWins() throws Exception {
        HubFixtures.booking(jdbc, 9_100_060, "HUB060", "MRDN", "HK", List.of(new Seg(9_100_061, 1, "Z1", "Z1 412", DEPARTURE, "HK")));

        assertEquals("APPLIED", result(event("late", "Z1 412", "DLY", 45, "2026-12-10T06:00:00+05:30")));
        assertEquals("STALE", result(event("early", "Z1 412", "CNX", 0, "2026-12-10T05:00:00+05:30")));

        assertEquals("DLY", jdbc.queryForObject("SELECT STS_CD FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = DATE '2026-12-10'", String.class).trim());
        assertEquals(45, jdbc.queryForObject("SELECT DLY_MIN FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = DATE '2026-12-10'", Integer.class));
        assertEquals("HK", segmentStatus(9_100_061));
    }

    @Test
    void sameStatusWithALaterTimeIsNotNewsButRefreshesTheTimestamp() throws Exception {
        HubFixtures.booking(jdbc, 9_100_070, "HUB070", "MRDN", "HK", List.of(new Seg(9_100_071, 1, "Z1", "Z1 412", DEPARTURE, "HK")));

        assertEquals("APPLIED", result(event("e1", "Z1 412", "DLY", 45, "2026-12-10T06:00:00+05:30")));
        int emitted = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB070'", Integer.class);
        assertEquals("UNCHANGED", result(event("e2", "Z1 412", "DLY", 45, "2026-12-10T06:30:00+05:30")));

        assertEquals(emitted, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB070'", Integer.class));
        assertEquals(LocalDateTime.of(2026, 12, 10, 6, 30), jdbc.queryForObject(
                "SELECT UPD_DT FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = DATE '2026-12-10'", java.sql.Timestamp.class).toLocalDateTime());
    }

    @Test
    void onlyActiveSegmentsOnThatFlightAndDateAreTouched() throws Exception {
        List<Seg> segments = new ArrayList<>();
        segments.add(new Seg(9_100_081, 1, "Z1", "Z1 412", DEPARTURE, "XX"));
        segments.add(new Seg(9_100_082, 2, "Z1", "Z1 412", DEPARTURE.plusDays(1), "HK"));
        HubFixtures.booking(jdbc, 9_100_080, "HUB080", "MRDN", "HK", segments);

        assertEquals("APPLIED", result(event("e1", "Z1 412", "CNX", 0, "2026-12-10T05:40:00+05:30")));

        assertEquals("XX", segmentStatus(9_100_081));
        assertEquals("HK", segmentStatus(9_100_082));
        assertEquals(Set.of(), eventTypes("HUB080"));
    }

    @Test
    void anOnTimeEventUpdatesTheFlightOnly() throws Exception {
        HubFixtures.booking(jdbc, 9_100_090, "HUB090", "MRDN", "HK", List.of(new Seg(9_100_091, 1, "Z1", "Z1 412", DEPARTURE, "HK")));

        assertEquals("APPLIED", result(event("e1", "Z1 412", "ONT", 0, "2026-12-10T05:40:00+05:30")));

        assertEquals("HK", segmentStatus(9_100_091));
        assertEquals(Set.of(), eventTypes("HUB090"));
    }
}
