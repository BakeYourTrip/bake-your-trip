package com.bakeyourtrip.trip;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.bakeyourtrip.common.Money;
import com.bakeyourtrip.common.StatusText;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.security.Scope;
import com.bakeyourtrip.trip.TripView.FlightStatusView;
import com.bakeyourtrip.trip.TripView.RefundView;
import com.bakeyourtrip.trip.TripView.TripSegment;

@Repository
class TripRepository {

    private final JdbcTemplate jdbc;

    TripRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    TripView find(Scope.Clause scope, String pnr) {
        List<Object> args = new ArrayList<>();
        args.add(pnr);
        args.addAll(scope.params());
        List<Header> headers = jdbc.query(
                "SELECT h.BKG_ID, h.PNR, h.CORP_CD, h.BKG_STAT_CD FROM BKG_HDR h WHERE h.PNR = ? AND h.DEL_FLG = 'N' AND "
                        + scope.sql(),
                (rs, i) -> new Header(rs.getLong("BKG_ID"), rs.getString("PNR").trim(),
                        rs.getString("CORP_CD") == null ? null : rs.getString("CORP_CD").trim(),
                        rs.getString("BKG_STAT_CD").trim()),
                args.toArray());
        if (headers.isEmpty()) {
            return null;
        }
        Header header = headers.get(0);
        List<Refund> refunds = refunds(header.id());
        List<TripSegment> segments = jdbc.query(
                "SELECT s.SEG_ID, s.SEG_NO, s.CARR_CD, s.FLT_NO, s.ORIG, s.DEST, s.DEP_DT, s.ARR_DT, s.CABIN_CD, "
                        + "s.SEG_STAT_CD, f.STS_CD, f.DLY_MIN, f.UPD_DT AS FS_UPD "
                        + "FROM BKG_SEG s LEFT JOIN FLT_STAT f ON f.CARR_CD = s.CARR_CD AND f.FLT_NO = s.FLT_NO "
                        + "AND f.DEP_DATE = CAST(s.DEP_DT AS date) WHERE s.BKG_ID = ? ORDER BY s.SEG_NO",
                (rs, i) -> {
                    long segId = rs.getLong("SEG_ID");
                    String statusCd = rs.getString("STS_CD");
                    FlightStatusView flight = statusCd == null ? null
                            : new FlightStatusView(statusCd.trim(), rs.getInt("DLY_MIN"),
                                    Times.iso(rs.getObject("FS_UPD", LocalDateTime.class)));
                    return new TripSegment(segId, rs.getInt("SEG_NO"), rs.getString("CARR_CD").trim(),
                            rs.getString("FLT_NO"), rs.getString("ORIG").trim(), rs.getString("DEST").trim(),
                            Times.iso(rs.getObject("DEP_DT", LocalDateTime.class)),
                            Times.iso(rs.getObject("ARR_DT", LocalDateTime.class)), rs.getString("CABIN_CD").trim(),
                            rs.getString("SEG_STAT_CD").trim(), flight, latest(refunds, segId));
                },
                header.id());
        return new TripView(header.pnr(), header.corpCd(), header.status(), StatusText.booking(header.status()), segments);
    }

    /** Refund requests of the booking, newest first. */
    private List<Refund> refunds(long bookingId) {
        return jdbc.query(
                "SELECT RFND_REF, SEG_IDS, REQ_AMT, STS, REQ_DT FROM RFND_REQ WHERE BKG_ID = ? AND DEL_FLG = 'N' "
                        + "ORDER BY REQ_DT DESC, RFND_REF DESC",
                (rs, i) -> new Refund(rs.getString("RFND_REF").trim(), segmentIds(rs.getString("SEG_IDS")),
                        rs.getLong("REQ_AMT"), rs.getString("STS").trim(), rs.getObject("REQ_DT", LocalDateTime.class)),
                bookingId);
    }

    private static RefundView latest(List<Refund> refunds, long segId) {
        for (Refund r : refunds) {
            if (r.segIds().contains(segId)) {
                return new RefundView(r.ref(), r.status(), Money.toRupees(r.amount()), Times.iso(r.requestedAt()));
            }
        }
        return null;
    }

    private static List<Long> segmentIds(String csv) {
        List<Long> ids = new ArrayList<>();
        if (csv != null) {
            for (String part : csv.split(",")) {
                if (!part.isBlank()) {
                    ids.add(Long.parseLong(part.trim()));
                }
            }
        }
        return ids;
    }

    private record Header(long id, String pnr, String corpCd, String status) {
    }

    private record Refund(String ref, List<Long> segIds, long amount, String status, LocalDateTime requestedAt) {
    }
}
