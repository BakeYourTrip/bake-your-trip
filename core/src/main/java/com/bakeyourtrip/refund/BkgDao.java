package com.bakeyourtrip.refund;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Booking header and segment access shared by the SOAP services. Soft-deleted bookings are never returned. */
@Repository
public class BkgDao {

    private static final String SEG_COLUMNS = "SEG_ID, BKG_ID, SEG_NO, CARR_CD, FLT_NO, DEP_DT, ARR_DT, FARE_BASIS, CABIN_CD, "
            + "BASE_FARE, TAX_AMT, SEG_STAT_CD, TKT_NO";

    private final JdbcTemplate jdbc;

    public BkgDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<BkgVo> findByPnr(String pnr) {
        return jdbc.query("""
                SELECT h.BKG_ID, h.PNR, h.CORP_CD, c.TIER_CD, h.BKG_STAT_CD, h.TOT_AMT, h.CNV_FEE
                  FROM BKG_HDR h LEFT JOIN CORP_ACCT c ON c.CORP_CD = h.CORP_CD
                 WHERE h.PNR = ? AND h.DEL_FLG = 'N'
                """, (rs, i) -> new BkgVo(rs.getLong(1), rs.getString(2).trim(), trim(rs.getString(3)), trim(rs.getString(4)),
                trim(rs.getString(5)), rs.getLong(6), rs.getLong(7)), pnr).stream().findFirst();
    }

    public List<SegVo> segments(long bkgId) {
        return jdbc.query("SELECT " + SEG_COLUMNS + " FROM BKG_SEG WHERE BKG_ID = ? ORDER BY SEG_NO", (rs, i) -> segment(rs), bkgId);
    }

    public void updateSegmentStatus(long segId, String statCd) {
        jdbc.update("UPDATE BKG_SEG SET SEG_STAT_CD = ? WHERE SEG_ID = ?", statCd, segId);
    }

    public void updateHeaderStatus(long bkgId, String statCd, LocalDateTime now) {
        jdbc.update("UPDATE BKG_HDR SET BKG_STAT_CD = ?, UPD_DT = ? WHERE BKG_ID = ?", statCd, now, bkgId);
    }

    public void touchHeader(long bkgId, LocalDateTime now) {
        jdbc.update("UPDATE BKG_HDR SET UPD_DT = ? WHERE BKG_ID = ?", now, bkgId);
    }

    public void reissueSegment(long segId, String fltNo, LocalDateTime depDt, LocalDateTime arrDt, String tktNo) {
        jdbc.update("UPDATE BKG_SEG SET FLT_NO = ?, DEP_DT = ?, ARR_DT = ?, TKT_NO = ? WHERE SEG_ID = ?",
                fltNo, depDt, arrDt, tktNo, segId);
    }

    private static SegVo segment(ResultSet rs) throws SQLException {
        return new SegVo(rs.getLong(1), rs.getLong(2), rs.getInt(3), trim(rs.getString(4)), rs.getString(5),
                rs.getObject(6, LocalDateTime.class), rs.getObject(7, LocalDateTime.class), rs.getString(8), trim(rs.getString(9)),
                rs.getLong(10), rs.getLong(11), trim(rs.getString(12)), rs.getString(13));
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
