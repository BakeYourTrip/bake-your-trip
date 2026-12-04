package com.bakeyourtrip.booking;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.bakeyourtrip.booking.BookingView.SegmentView;
import com.bakeyourtrip.common.Money;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.common.StatusText;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.security.Scope;

@Repository
class BookingRepository {

    private static final String HEADER_COLUMNS =
            "h.BKG_ID, h.PNR, h.CORP_CD, h.PAX_ID, h.BKG_STAT_CD, h.BKG_CHNL, h.TOT_AMT, h.CNV_FEE, h.CRT_DT";

    private final JdbcTemplate jdbc;

    BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Page<BookingView> search(Scope.Clause scope, BookingFilter filter, Paging paging) {
        StringBuilder where = new StringBuilder(" WHERE h.DEL_FLG = 'N' AND ").append(scope.sql());
        List<Object> args = new ArrayList<>(scope.params());
        if (filter.corpCd() != null) {
            where.append(" AND h.CORP_CD = ?");
            args.add(filter.corpCd());
        }
        if (filter.paxId() != null) {
            where.append(" AND h.PAX_ID = ?");
            args.add(filter.paxId());
        }
        if (filter.status() != null) {
            where.append(" AND h.BKG_STAT_CD = ?");
            args.add(filter.status());
        }
        if (filter.fromDate() != null) {
            where.append(" AND h.CRT_DT >= ?");
            args.add(Timestamp.valueOf(filter.fromDate().atStartOfDay()));
        }
        if (filter.toDate() != null) {
            where.append(" AND h.CRT_DT < ?");
            args.add(Timestamp.valueOf(filter.toDate().plusDays(1).atStartOfDay()));
        }
        Long total = jdbc.queryForObject("SELECT count(*) FROM BKG_HDR h" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(paging.size());
        pageArgs.add(paging.offset());
        List<Header> headers = jdbc.query(
                "SELECT " + HEADER_COLUMNS + " FROM BKG_HDR h" + where + " ORDER BY h.CRT_DT DESC, h.BKG_ID DESC LIMIT ? OFFSET ?",
                (rs, i) -> header(rs), pageArgs.toArray());
        return paging.result(assemble(headers), total == null ? 0 : total);
    }

    BookingView findByPnr(Scope.Clause scope, String pnr) {
        List<Object> args = new ArrayList<>();
        args.add(pnr);
        args.addAll(scope.params());
        List<Header> headers = jdbc.query(
                "SELECT " + HEADER_COLUMNS + " FROM BKG_HDR h WHERE h.PNR = ? AND h.DEL_FLG = 'N' AND " + scope.sql(),
                (rs, i) -> header(rs), args.toArray());
        List<BookingView> views = assemble(headers);
        return views.isEmpty() ? null : views.get(0);
    }

    private List<BookingView> assemble(List<Header> headers) {
        if (headers.isEmpty()) {
            return List.of();
        }
        Map<Long, List<SegmentView>> segments = segmentsFor(headers.stream().map(Header::id).toList());
        return headers.stream()
                .map(h -> new BookingView(h.pnr(), h.corpCd(), h.paxId(), h.status(), StatusText.booking(h.status()),
                        h.channel(), Money.toRupees(h.total()), Money.toRupees(h.fee()), Times.iso(h.createdAt()),
                        segments.getOrDefault(h.id(), List.of())))
                .toList();
    }

    private Map<Long, List<SegmentView>> segmentsFor(List<Long> bookingIds) {
        String marks = String.join(",", Collections.nCopies(bookingIds.size(), "?"));
        Map<Long, List<SegmentView>> out = new HashMap<>();
        jdbc.query("SELECT BKG_ID, SEG_ID, SEG_NO, CARR_CD, FLT_NO, ORIG, DEST, DEP_DT, ARR_DT, FARE_BASIS, CABIN_CD, "
                + "BASE_FARE, TAX_AMT, SEG_STAT_CD, TKT_NO FROM BKG_SEG WHERE BKG_ID IN (" + marks + ") ORDER BY BKG_ID, SEG_NO",
                rs -> {
                    out.computeIfAbsent(rs.getLong("BKG_ID"), k -> new ArrayList<>()).add(segment(rs));
                }, bookingIds.toArray());
        return out;
    }

    private static SegmentView segment(ResultSet rs) throws SQLException {
        return new SegmentView(
                rs.getLong("SEG_ID"),
                rs.getInt("SEG_NO"),
                text(rs, "CARR_CD"),
                text(rs, "FLT_NO"),
                text(rs, "ORIG"),
                text(rs, "DEST"),
                Times.iso(rs.getObject("DEP_DT", LocalDateTime.class)),
                Times.iso(rs.getObject("ARR_DT", LocalDateTime.class)),
                text(rs, "FARE_BASIS"),
                text(rs, "CABIN_CD"),
                Money.toRupees(rs.getLong("BASE_FARE")),
                Money.toRupees(rs.getLong("TAX_AMT")),
                text(rs, "SEG_STAT_CD"),
                text(rs, "TKT_NO"));
    }

    private static Header header(ResultSet rs) throws SQLException {
        return new Header(rs.getLong("BKG_ID"), text(rs, "PNR"), text(rs, "CORP_CD"), rs.getLong("PAX_ID"),
                text(rs, "BKG_STAT_CD"), text(rs, "BKG_CHNL"), rs.getLong("TOT_AMT"), rs.getLong("CNV_FEE"),
                rs.getObject("CRT_DT", LocalDateTime.class));
    }

    private static String text(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        return value == null ? null : value.trim();
    }

    private record Header(long id, String pnr, String corpCd, long paxId, String status, String channel, long total,
            long fee, LocalDateTime createdAt) {
    }
}
