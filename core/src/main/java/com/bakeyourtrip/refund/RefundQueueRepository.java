package com.bakeyourtrip.refund;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.Money;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.common.StatusText;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;

@Repository
class RefundQueueRepository {

    private static final String SELECT =
            "SELECT r.RFND_REF, h.PNR, h.CORP_CD, r.SEG_IDS, r.REQ_AMT, r.PNLTY_AMT, r.STS, r.RSN_CD, r.REQ_BY, r.REQ_DT "
                    + "FROM RFND_REQ r JOIN BKG_HDR h ON h.BKG_ID = r.BKG_ID WHERE r.DEL_FLG = 'N'";

    private final JdbcTemplate jdbc;
    private final EventPublisher events;

    RefundQueueRepository(JdbcTemplate jdbc, EventPublisher events) {
        this.jdbc = jdbc;
        this.events = events;
    }

    Page<RefundQueueDto> list(String status, Paging paging) {
        String filter = status == null ? "" : " AND r.STS = ?";
        Object[] args = status == null ? new Object[0] : new Object[] {status};
        Long total = jdbc.queryForObject(
                "SELECT count(*) FROM RFND_REQ r WHERE r.DEL_FLG = 'N'" + filter, Long.class, args);
        List<Object> pageArgs = new ArrayList<>(List.of(args));
        pageArgs.add(paging.size());
        pageArgs.add(paging.offset());
        List<RefundQueueDto> items = jdbc.query(
                SELECT + filter + " ORDER BY r.REQ_DT DESC, r.RFND_REF DESC LIMIT ? OFFSET ?",
                (rs, i) -> dto(rs), pageArgs.toArray());
        return paging.result(items, total == null ? 0 : total);
    }

    RefundQueueDto find(String rfndRef) {
        List<RefundQueueDto> found = jdbc.query(SELECT + " AND r.RFND_REF = ?", (rs, i) -> dto(rs), rfndRef);
        return found.isEmpty() ? null : found.get(0);
    }

    /**
     * Moves a pending request to {@code A} (approved) or {@code R} (rejected) and tells subscribers.
     * Requests that are not pending are left alone and answered with 409.
     */
    @Transactional
    RefundQueueDto decide(String rfndRef, String newStatus, String decidedBy, LocalDateTime now) {
        int changed = jdbc.update(
                "UPDATE RFND_REQ SET STS = ?, APPR_BY = ?, UPD_DT = ? WHERE RFND_REF = ? AND DEL_FLG = 'N' AND STS = 'P'",
                newStatus, decidedBy, now, rfndRef);
        RefundQueueDto updated = find(rfndRef);
        if (updated == null) {
            throw ApiException.notFound("Refund " + rfndRef + " not found");
        }
        if (changed == 0) {
            throw ApiException.conflict("refund_not_pending",
                    "Refund " + rfndRef + " is " + updated.statusText().toLowerCase() + " and can no longer be decided");
        }
        Long amount = jdbc.queryForObject("SELECT REQ_AMT FROM RFND_REQ WHERE RFND_REF = ?", Long.class, rfndRef);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundRef", rfndRef);
        data.put("status", newStatus);
        data.put("amount", Money.toRupees(amount));
        events.publish(EventTypes.REFUND_STATUS_CHANGED, updated.pnr(), updated.corpCd(), data);
        return updated;
    }

    private static RefundQueueDto dto(java.sql.ResultSet rs) throws java.sql.SQLException {
        String status = rs.getString("STS").trim();
        String corp = rs.getString("CORP_CD");
        return new RefundQueueDto(rs.getString("RFND_REF").trim(), rs.getString("PNR").trim(),
                corp == null ? null : corp.trim(), segmentIds(rs.getString("SEG_IDS")),
                Money.toRupees(rs.getLong("REQ_AMT")), Money.toRupees(rs.getLong("PNLTY_AMT")), status,
                StatusText.refund(status), rs.getString("RSN_CD").trim(), rs.getString("REQ_BY"),
                Times.iso(rs.getObject("REQ_DT", LocalDateTime.class)));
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
}
