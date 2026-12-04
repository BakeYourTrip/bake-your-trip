package com.bakeyourtrip.refund;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RefundDao {

    private static final String SELECT = """
            SELECT r.RFND_REF, r.BKG_ID, h.PNR, r.SEG_IDS, r.REQ_AMT, r.PNLTY_AMT, r.STS, r.RSN_CD, r.CLNT_REF, r.REQ_BY,
                   r.APPR_BY, r.REQ_DT, r.UPD_DT
              FROM RFND_REQ r JOIN BKG_HDR h ON h.BKG_ID = r.BKG_ID
            """;

    private final JdbcTemplate jdbc;

    public RefundDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<RfndVo> findByRef(String rfndRef) {
        return jdbc.query(SELECT + " WHERE r.RFND_REF = ? AND r.DEL_FLG = 'N'", (rs, i) -> refund(rs), rfndRef).stream().findFirst();
    }

    /** The newest refund of the booking with this client reference that is not withdrawn and was requested since {@code since}. */
    public Optional<RfndVo> findRecentByClientRef(long bkgId, String clntRef, LocalDateTime since) {
        return jdbc.query(SELECT + " WHERE r.BKG_ID = ? AND r.CLNT_REF = ? AND r.STS <> 'X' AND r.DEL_FLG = 'N' AND r.REQ_DT > ? "
                + "ORDER BY r.REQ_DT DESC LIMIT 1", (rs, i) -> refund(rs), bkgId, clntRef, since).stream().findFirst();
    }

    /** Serialises concurrent requests that carry the same client reference for the same booking, until the transaction ends. */
    public void lockClientRef(long bkgId, String clntRef) {
        jdbc.query("SELECT pg_advisory_xact_lock(hashtext(?))", rs -> {
            return null;
        }, bkgId + ":" + clntRef);
    }

    public String insert(long bkgId, String segIds, long reqAmt, long pnltyAmt, String sts, String rsnCd, String clntRef, String reqBy,
            String apprBy, LocalDateTime now, LocalDateTime updDt) {
        String ref = jdbc.queryForObject("SELECT 'RF' || lpad(nextval('RFND_REF_SEQ')::text, 8, '0')", String.class);
        jdbc.update("INSERT INTO RFND_REQ (RFND_REF, BKG_ID, SEG_IDS, REQ_AMT, PNLTY_AMT, STS, RSN_CD, CLNT_REF, REQ_BY, APPR_BY, "
                + "REQ_DT, UPD_DT, DEL_FLG) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'N')",
                ref, bkgId, segIds, reqAmt, pnltyAmt, sts, rsnCd, clntRef, reqBy, apprBy, now, updDt);
        return ref;
    }

    private static RfndVo refund(ResultSet rs) throws SQLException {
        return new RfndVo(rs.getString(1).trim(), rs.getLong(2), rs.getString(3).trim(), rs.getString(4), rs.getLong(5), rs.getLong(6),
                rs.getString(7).trim(), rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11),
                rs.getObject(12, LocalDateTime.class), rs.getObject(13, LocalDateTime.class));
    }
}
