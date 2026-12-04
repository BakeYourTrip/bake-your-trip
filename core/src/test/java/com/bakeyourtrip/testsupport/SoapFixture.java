package com.bakeyourtrip.testsupport;

import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;

/** Inserts and removes the bookings, segments and fare rules that the SOAP tests work on (ids from 900000). */
public class SoapFixture {

    public static final long PAX = 900001;

    private final JdbcTemplate jdbc;

    public SoapFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void clean() {
        jdbc.update("DELETE FROM WEBHOOK_EVT WHERE PNR IN (SELECT PNR FROM BKG_HDR WHERE BKG_ID >= 900000)");
        jdbc.update("DELETE FROM RFND_LDGR WHERE BKG_ID >= 900000");
        jdbc.update("DELETE FROM RFND_REQ WHERE BKG_ID >= 900000");
        jdbc.update("DELETE FROM PYMT_TXN WHERE BKG_ID >= 900000");
        jdbc.update("DELETE FROM BKG_SEG WHERE BKG_ID >= 900000");
        jdbc.update("DELETE FROM BKG_HDR WHERE BKG_ID >= 900000");
        jdbc.update("DELETE FROM FARE_RL WHERE FARE_BASIS LIKE 'ZT%'");
        jdbc.update("DELETE FROM PAX_MST WHERE PAX_ID >= 900000");
    }

    public void traveller() {
        jdbc.update("INSERT INTO PAX_MST (PAX_ID, ORG_ID, FIRST_NM, LAST_NM, EMAIL_ID, DEL_FLG, CRT_DT) "
                + "VALUES (?, NULL, 'Test', 'Traveller', 'soap.test@example.com', 'N', '2025-01-01 10:00:00')", PAX);
    }

    public void rule(String carrier, String fareBasis, double pct, long capPaise) {
        jdbc.update("INSERT INTO FARE_RL (CARR_CD, FARE_BASIS, RL_CAT, CNX_PCT, CNX_CAP, RL_TXT, EFF_FROM, EFF_TO) "
                + "VALUES (?, ?, '16', ?, ?, ?, '2024-01-01', NULL)", carrier, fareBasis, pct, capPaise,
                "Cancellation: " + pct + "% of total fare, maximum INR " + (capPaise / 100) + " per booking");
    }

    public void booking(long bkgId, String pnr, String corpCd, String status, long total, long convenienceFee) {
        jdbc.update("INSERT INTO BKG_HDR (BKG_ID, PNR, CORP_CD, PAX_ID, BKG_STAT_CD, BKG_CHNL, TOT_AMT, CNV_FEE, CRT_DT, DEL_FLG) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, '2026-11-20 09:00:00', 'N')", bkgId, pnr, corpCd, PAX, status,
                corpCd == null ? "WEB" : "CORP", total, convenienceFee);
    }

    public void segment(long segId, long bkgId, int segNo, String carrier, String flightNo, LocalDateTime dep, LocalDateTime arr,
            String fareBasis, long base, long tax, String status, String ticketNo) {
        jdbc.update("INSERT INTO BKG_SEG (SEG_ID, BKG_ID, SEG_NO, CARR_CD, FLT_NO, ORIG, DEST, DEP_DT, ARR_DT, FARE_BASIS, CABIN_CD, "
                + "BASE_FARE, TAX_AMT, SEG_STAT_CD, TKT_NO) VALUES (?, ?, ?, ?, ?, 'DEL', 'BOM', ?, ?, ?, 'Y', ?, ?, ?, ?)",
                segId, bkgId, segNo, carrier, flightNo, dep, arr, fareBasis, base, tax, status, ticketNo);
    }

    public void payment(long txnId, long bkgId, String pg, long amt, String status) {
        jdbc.update("INSERT INTO PYMT_TXN (TXN_ID, BKG_ID, PG_CD, AMT, TXN_STS, TXN_DT) VALUES (?, ?, ?, ?, ?, '2026-11-20 09:01:00')",
                txnId, bkgId, pg, amt, status);
    }

    public void ledger(long ldgrId, String rfndRef, long bkgId, String type, long amt, String status) {
        jdbc.update("INSERT INTO RFND_LDGR (LDGR_ID, RFND_REF, BKG_ID, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF) "
                + "VALUES (?, ?, ?, ?, ?, ?, '2026-11-25 12:00:00', 'PG-1')", ldgrId, rfndRef, bkgId, type, amt, status);
    }

    public void refundRequest(String rfndRef, long bkgId, String segIds, long amt, long penalty, String sts) {
        refundRequest(rfndRef, bkgId, segIds, amt, penalty, sts, null, java.time.LocalDateTime.of(2026, 11, 24, 10, 0));
    }

    public void refundRequest(String rfndRef, long bkgId, String segIds, long amt, long penalty, String sts, String clntRef,
            java.time.LocalDateTime requestedAt) {
        jdbc.update("INSERT INTO RFND_REQ (RFND_REF, BKG_ID, SEG_IDS, REQ_AMT, PNLTY_AMT, STS, RSN_CD, CLNT_REF, REQ_BY, REQ_DT, DEL_FLG) "
                + "VALUES (?, ?, ?, ?, ?, ?, 'VOL', ?, 'fixture', ?, 'N')", rfndRef, bkgId, segIds, amt, penalty, sts, clntRef, requestedAt);
    }
}
