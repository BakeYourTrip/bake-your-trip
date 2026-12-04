package com.bakeyourtrip.supplier;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;

/**
 * Applies flight status changes, whether pushed by the hub or found by the poll: keeps the latest status per
 * flight in {@code FLT_STAT}, moves the affected segments (and their bookings) and emits webhook events.
 */
@Service
public class FlightStatusService {

    /** A delay of at least this many minutes counts as a schedule change for the booked segments. */
    static final int SCHEDULE_CHANGE_MINUTES = 60;

    public enum Result {
        /** The status differs from the stored one and has been applied. */
        APPLIED,
        /** Newer than the stored status but identical to it. */
        UNCHANGED,
        /** Older than, or at the same moment as, the stored status (a repeated or late event). */
        STALE
    }

    public record Outcome(Result result, int bookings) {
    }

    private final JdbcTemplate jdbc;
    private final EventPublisher events;
    private final BusinessClock clock;

    public FlightStatusService(JdbcTemplate jdbc, EventPublisher events, BusinessClock clock) {
        this.jdbc = jdbc;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Outcome apply(String carrier, String flightNo, LocalDate depDate, String statusCd, int delayMin, LocalDateTime occurredAt) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?))", rs -> {
        }, carrier + "|" + flightNo + "|" + depDate);

        List<Map<String, Object>> current = jdbc.queryForList(
                "SELECT STS_CD, DLY_MIN, UPD_DT FROM FLT_STAT WHERE CARR_CD = ? AND FLT_NO = ? AND DEP_DATE = ?",
                carrier, flightNo, java.sql.Date.valueOf(depDate));
        boolean changed = true;
        if (!current.isEmpty()) {
            LocalDateTime stored = ((Timestamp) current.get(0).get("UPD_DT")).toLocalDateTime();
            if (!occurredAt.isAfter(stored)) {
                return new Outcome(Result.STALE, 0);
            }
            String storedStatus = ((String) current.get(0).get("STS_CD")).trim();
            int storedDelay = ((Number) current.get(0).get("DLY_MIN")).intValue();
            changed = !storedStatus.equals(statusCd) || storedDelay != delayMin;
        }
        jdbc.update("""
                INSERT INTO FLT_STAT (CARR_CD, FLT_NO, DEP_DATE, STS_CD, DLY_MIN, UPD_DT) VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (CARR_CD, FLT_NO, DEP_DATE)
                DO UPDATE SET STS_CD = EXCLUDED.STS_CD, DLY_MIN = EXCLUDED.DLY_MIN, UPD_DT = EXCLUDED.UPD_DT
                """, carrier, flightNo, java.sql.Date.valueOf(depDate), statusCd, delayMin, Timestamp.valueOf(occurredAt));
        if (!changed) {
            return new Outcome(Result.UNCHANGED, 0);
        }
        if ("ONT".equals(statusCd)) {
            return new Outcome(Result.APPLIED, 0);
        }
        return new Outcome(Result.APPLIED, disrupt(carrier, flightNo, depDate, statusCd, delayMin));
    }

    private int disrupt(String carrier, String flightNo, LocalDate depDate, String statusCd, int delayMin) {
        String target = switch (statusCd) {
            case "CNX" -> "UN";
            case "DIV" -> "TK";
            case "DLY" -> delayMin >= SCHEDULE_CHANGE_MINUTES ? "TK" : null;
            default -> null;
        };
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT s.SEG_ID, s.BKG_ID, s.SEG_STAT_CD, h.PNR, h.CORP_CD, h.BKG_STAT_CD
                  FROM BKG_SEG s JOIN BKG_HDR h ON h.BKG_ID = s.BKG_ID
                 WHERE s.CARR_CD = ? AND s.FLT_NO = ? AND CAST(s.DEP_DT AS date) = ?
                   AND s.SEG_STAT_CD IN ('HK', 'TK') AND h.DEL_FLG = 'N'
                 ORDER BY h.PNR, s.SEG_NO
                """, carrier, flightNo, java.sql.Date.valueOf(depDate));

        Map<Long, List<Map<String, Object>>> byBooking = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byBooking.computeIfAbsent(((Number) row.get("BKG_ID")).longValue(), k -> new ArrayList<>()).add(row);
        }
        for (Map.Entry<Long, List<Map<String, Object>>> entry : byBooking.entrySet()) {
            long bookingId = entry.getKey();
            List<Map<String, Object>> segments = entry.getValue();
            String pnr = ((String) segments.get(0).get("PNR")).trim();
            Object corp = segments.get(0).get("CORP_CD");
            String corpCd = corp == null ? null : corp.toString().trim();

            List<Long> segIds = new ArrayList<>();
            List<Map<String, Object>> moved = new ArrayList<>();
            for (Map<String, Object> segment : segments) {
                long segId = ((Number) segment.get("SEG_ID")).longValue();
                segIds.add(segId);
                String from = ((String) segment.get("SEG_STAT_CD")).trim();
                if (target != null && !target.equals(from)) {
                    jdbc.update("UPDATE BKG_SEG SET SEG_STAT_CD = ? WHERE SEG_ID = ?", target, segId);
                    moved.add(Map.of("segId", segId, "status", target));
                }
            }

            Map<String, Object> disrupted = new LinkedHashMap<>();
            disrupted.put("carrier", carrier);
            disrupted.put("flightNo", flightNo);
            disrupted.put("depDate", depDate.toString());
            disrupted.put("statusCd", statusCd);
            disrupted.put("delayMin", delayMin);
            disrupted.put("segIds", segIds);
            events.publish(EventTypes.FLIGHT_DISRUPTED, pnr, corpCd, disrupted);

            if (!moved.isEmpty()) {
                String header = bookingStatus(bookingId, ((String) segments.get(0).get("BKG_STAT_CD")).trim());
                jdbc.update("UPDATE BKG_HDR SET BKG_STAT_CD = ?, UPD_DT = ? WHERE BKG_ID = ?", header,
                        Timestamp.valueOf(clock.now()), bookingId);
                Map<String, Object> updated = new LinkedHashMap<>();
                updated.put("status", header);
                updated.put("segments", moved);
                events.publish(EventTypes.BOOKING_UPDATED, pnr, corpCd, updated);
            }
        }
        return byBooking.size();
    }

    /** The booking is unable when every segment is, accepted-with-changes when one is, otherwise unchanged. */
    private String bookingStatus(long bookingId, String current) {
        List<String> all = jdbc.queryForList("SELECT SEG_STAT_CD FROM BKG_SEG WHERE BKG_ID = ?", String.class, bookingId)
                .stream().map(String::trim).toList();
        if (!all.isEmpty() && all.stream().allMatch("UN"::equals)) {
            return "UN";
        }
        if ("HK".equals(current) && all.contains("TK")) {
            return "TK";
        }
        return current;
    }
}
