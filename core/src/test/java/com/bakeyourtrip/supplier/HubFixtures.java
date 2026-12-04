package com.bakeyourtrip.supplier;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

/** Rows for the tests of flights, refunds and reporting; ids are in a range no other data uses. */
public final class HubFixtures {

    public static final long PAX_ID = 9_100_001L;

    private HubFixtures() {
    }

    public record Seg(long segId, int segNo, String carrier, String flightNo, LocalDateTime departure, String status) {
    }

    public static void traveller(JdbcTemplate jdbc) {
        jdbc.update("""
                INSERT INTO PAX_MST (PAX_ID, ORG_ID, FIRST_NM, LAST_NM, EMAIL_ID, MOB_NO, KC_SUB, DEL_FLG, CRT_DT)
                VALUES (?, NULL, 'Hub', 'Tester', 'hub.tester@example.com', NULL, NULL, 'N', ?)
                ON CONFLICT (PAX_ID) DO NOTHING
                """, PAX_ID, Timestamp.valueOf(LocalDateTime.of(2026, 11, 1, 10, 0)));
    }

    public static void booking(JdbcTemplate jdbc, long bookingId, String pnr, String corpCd, String status, List<Seg> segments) {
        traveller(jdbc);
        jdbc.update("""
                INSERT INTO BKG_HDR (BKG_ID, PNR, CORP_CD, PAX_ID, BKG_STAT_CD, BKG_CHNL, TOT_AMT, CNV_FEE, CRT_DT, UPD_DT, DEL_FLG)
                VALUES (?, ?, ?, ?, ?, ?, 1000000, 0, ?, NULL, 'N')
                """, bookingId, pnr, corpCd, PAX_ID, status, corpCd == null ? "WEB" : "CORP",
                Timestamp.valueOf(LocalDateTime.of(2026, 11, 2, 10, 14)));
        for (Seg s : segments) {
            jdbc.update("""
                    INSERT INTO BKG_SEG (SEG_ID, BKG_ID, SEG_NO, CARR_CD, FLT_NO, ORIG, DEST, DEP_DT, ARR_DT, FARE_BASIS, CABIN_CD,
                                         BASE_FARE, TAX_AMT, SEG_STAT_CD, TKT_NO)
                    VALUES (?, ?, ?, ?, ?, 'DEL', 'BOM', ?, ?, 'YFLX', 'Y', 800000, 100000, ?, ?)
                    """, s.segId(), bookingId, s.segNo(), s.carrier(), s.flightNo(), Timestamp.valueOf(s.departure()),
                    Timestamp.valueOf(s.departure().plusHours(2)), s.status(), "9019" + String.format("%09d", s.segId()));
        }
    }

    public static void refund(JdbcTemplate jdbc, String ref, long bookingId, long amountPaise, String status, LocalDateTime updatedAt) {
        jdbc.update("""
                INSERT INTO RFND_REQ (RFND_REF, BKG_ID, SEG_IDS, REQ_AMT, PNLTY_AMT, STS, RSN_CD, CLNT_REF, REQ_BY, APPR_BY, REQ_DT, UPD_DT, DEL_FLG)
                VALUES (?, ?, '1', ?, 0, ?, 'VOL', NULL, 'desk', 'finance', ?, ?, 'N')
                """, ref, bookingId, amountPaise, status, Timestamp.valueOf(updatedAt.minusHours(1)), Timestamp.valueOf(updatedAt));
    }

    /** Removes everything the fixtures and the code under test wrote for the given bookings. */
    public static void remove(JdbcTemplate jdbc, long... bookingIds) {
        for (long id : bookingIds) {
            jdbc.update("DELETE FROM RFND_LDGR WHERE BKG_ID = ?", id);
            jdbc.update("DELETE FROM RFND_REQ WHERE BKG_ID = ?", id);
            jdbc.update("DELETE FROM WEBHOOK_EVT WHERE PNR = (SELECT PNR FROM BKG_HDR WHERE BKG_ID = ?)", id);
            jdbc.update("DELETE FROM BKG_SEG WHERE BKG_ID = ?", id);
            jdbc.update("DELETE FROM BKG_HDR WHERE BKG_ID = ?", id);
        }
        jdbc.update("DELETE FROM PAX_MST WHERE PAX_ID = ?", PAX_ID);
    }
}
