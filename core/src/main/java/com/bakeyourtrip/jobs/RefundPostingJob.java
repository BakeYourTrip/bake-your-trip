package com.bakeyourtrip.jobs;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.CRC32;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Money;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;

/**
 * Posts the customer credit for approved refunds.
 *
 * <p>A refund approved more than 30 minutes ago gets a {@code CR} ledger row. Three postings in a hundred (chosen
 * by a hash of the refund reference) are written as failed and tried again once a day has passed. A posted credit
 * moves the refund to disbursed and emits {@code refund.status_changed}.
 */
@Component
public class RefundPostingJob {

    private static final Logger LOG = LoggerFactory.getLogger(RefundPostingJob.class);
    static final int APPROVAL_WAIT_MINUTES = 30;
    static final int FAILURE_PERCENT = 3;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final EventPublisher events;
    private final BusinessClock clock;
    private final boolean enabled;
    private final Counter posted;
    private final Counter failed;
    private final Counter retried;
    private final AtomicBoolean running = new AtomicBoolean();

    public RefundPostingJob(JdbcTemplate jdbc, TransactionTemplate tx, EventPublisher events, BusinessClock clock,
            MeterRegistry meters, @Value("${byt.jobs.enabled:true}") boolean enabled) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.events = events;
        this.clock = clock;
        this.enabled = enabled;
        this.posted = meters.counter("byt.job.refund_posting", "outcome", "posted");
        this.failed = meters.counter("byt.job.refund_posting", "outcome", "failed");
        this.retried = meters.counter("byt.job.refund_posting", "outcome", "retried");
    }

    /** True when this refund's posting is one of the three in a hundred that fail on the first try. */
    public static boolean failsFirstPosting(String rfndRef) {
        CRC32 crc = new CRC32();
        crc.update(rfndRef.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return crc.getValue() % 100 < FAILURE_PERCENT;
    }

    @Scheduled(cron = "${byt.jobs.refund-posting.cron:0 */10 * * * *}")
    void scheduled() {
        if (enabled) {
            run();
        }
    }

    /** One pass over the refunds that are ready to post; returns how many were handled. */
    public int run() {
        if (!running.compareAndSet(false, true)) {
            return 0;
        }
        MDC.put("channel", "job");
        MDC.put("operation", "refund-posting");
        int handled = 0;
        try {
            LocalDateTime now = clock.now();
            List<Map<String, Object>> due = jdbc.queryForList("""
                    SELECT r.RFND_REF FROM RFND_REQ r
                     WHERE r.STS = 'A' AND r.DEL_FLG = 'N' AND COALESCE(r.UPD_DT, r.REQ_DT) <= ?
                       AND NOT EXISTS (SELECT 1 FROM RFND_LDGR l WHERE l.RFND_REF = r.RFND_REF AND l.TXN_TYP = 'CR'
                                          AND (l.POST_STS = 'P' OR l.POST_STS = 'H'
                                               OR (l.POST_STS = 'F' AND l.POST_DT > ?)))
                     ORDER BY r.UPD_DT, r.RFND_REF
                    """, Timestamp.valueOf(now.minusMinutes(APPROVAL_WAIT_MINUTES)), Timestamp.valueOf(now.minusDays(1)));
            for (Map<String, Object> row : due) {
                String ref = ((String) row.get("RFND_REF")).trim();
                try {
                    if (Boolean.TRUE.equals(tx.execute(status -> post(ref)))) {
                        handled++;
                    }
                } catch (RuntimeException e) {
                    LOG.error("refund posting failed", kv("refund", ref), e);
                }
            }
            if (handled > 0) {
                LOG.info("refund posting finished", kv("handled", handled));
            }
        } finally {
            MDC.remove("channel");
            MDC.remove("operation");
            running.set(false);
        }
        return handled;
    }

    private boolean post(String ref) {
        List<Map<String, Object>> locked = jdbc.queryForList("""
                SELECT r.BKG_ID, r.REQ_AMT, b.PNR, b.CORP_CD FROM RFND_REQ r JOIN BKG_HDR b ON b.BKG_ID = r.BKG_ID
                 WHERE r.RFND_REF = ? AND r.STS = 'A' AND r.DEL_FLG = 'N' FOR UPDATE OF r SKIP LOCKED
                """, ref);
        if (locked.isEmpty()) {
            return false;
        }
        long bookingId = ((Number) locked.get(0).get("BKG_ID")).longValue();
        long amount = ((Number) locked.get(0).get("REQ_AMT")).longValue();
        String pnr = ((String) locked.get(0).get("PNR")).trim();
        Object corp = locked.get(0).get("CORP_CD");
        String corpCd = corp == null ? null : corp.toString().trim();

        LocalDateTime now = clock.now();
        List<Map<String, Object>> earlier = jdbc.queryForList(
                "SELECT LDGR_ID FROM RFND_LDGR WHERE RFND_REF = ? AND TXN_TYP = 'CR' AND POST_STS = 'F' ORDER BY LDGR_ID DESC", ref);
        boolean retry = !earlier.isEmpty();
        boolean fails = !retry && failsFirstPosting(ref);

        if (fails) {
            long ledgerId = jdbc.queryForObject("SELECT nextval('RFND_LDGR_SEQ')", Long.class);
            jdbc.update("INSERT INTO RFND_LDGR (LDGR_ID, RFND_REF, BKG_ID, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF) VALUES (?, ?, ?, 'CR', ?, 'F', ?, NULL)",
                    ledgerId, ref, bookingId, amount, Timestamp.valueOf(now));
            failed.increment();
            return true;
        }
        long ledgerId;
        if (retry) {
            ledgerId = ((Number) earlier.get(0).get("LDGR_ID")).longValue();
            jdbc.update("UPDATE RFND_LDGR SET POST_STS = 'P', POST_DT = ?, PG_REF = ? WHERE LDGR_ID = ?",
                    Timestamp.valueOf(now), gatewayReference(ledgerId), ledgerId);
            retried.increment();
        } else {
            ledgerId = jdbc.queryForObject("SELECT nextval('RFND_LDGR_SEQ')", Long.class);
            jdbc.update("INSERT INTO RFND_LDGR (LDGR_ID, RFND_REF, BKG_ID, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF) VALUES (?, ?, ?, 'CR', ?, 'P', ?, ?)",
                    ledgerId, ref, bookingId, amount, Timestamp.valueOf(now), gatewayReference(ledgerId));
        }
        jdbc.update("UPDATE RFND_REQ SET STS = 'D', UPD_DT = ? WHERE RFND_REF = ?", Timestamp.valueOf(now), ref);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundRef", ref);
        data.put("status", "D");
        data.put("amount", Money.toRupees(amount));
        events.publish(EventTypes.REFUND_STATUS_CHANGED, pnr, corpCd, data);
        posted.increment();
        return true;
    }

    private static String gatewayReference(long ledgerId) {
        return "PG" + ledgerId;
    }
}
