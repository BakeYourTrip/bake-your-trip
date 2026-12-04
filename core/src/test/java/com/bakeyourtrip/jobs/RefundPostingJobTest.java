package com.bakeyourtrip.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.supplier.HubFixtures;
import com.bakeyourtrip.supplier.HubFixtures.Seg;
import com.bakeyourtrip.testsupport.AbstractDbTest;

@Transactional
class RefundPostingJobTest extends AbstractDbTest {

    @Autowired
    RefundPostingJob job;
    @Autowired
    BusinessClock clock;

    private static String refFor(boolean failing, int from) {
        for (int i = from; ; i++) {
            String ref = String.format("RF%08d", 90_000_000 + i);
            if (RefundPostingJob.failsFirstPosting(ref) == failing) {
                return ref;
            }
        }
    }

    private void booking() {
        HubFixtures.booking(jdbc, 9_100_100, "HUB100", "MRDN", "XX", List.of(new Seg(9_100_101, 1, "Z1", "Z1 412", LocalDateTime.of(2026, 12, 10, 7, 10), "XX")));
    }

    private Map<String, Object> refund(String ref) {
        return jdbc.queryForMap("SELECT STS, UPD_DT FROM RFND_REQ WHERE RFND_REF = ?", ref);
    }

    private List<Map<String, Object>> ledger(String ref) {
        return jdbc.queryForList("SELECT LDGR_ID, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF FROM RFND_LDGR WHERE RFND_REF = ? ORDER BY LDGR_ID", ref);
    }

    @Test
    void anApprovedRefundIsPostedOnceThirtyMinutesHavePassed() {
        booking();
        String ref = refFor(false, 0);
        HubFixtures.refund(jdbc, ref, 9_100_100, 862_000, "A", clock.now().minusMinutes(31));

        assertEquals(1, job.run());

        assertEquals("D", ((String) refund(ref).get("sts")).trim());
        List<Map<String, Object>> rows = ledger(ref);
        assertEquals(1, rows.size());
        assertEquals("CR", ((String) rows.get(0).get("txn_typ")).trim());
        assertEquals(862_000L, ((Number) rows.get(0).get("cr_amt")).longValue());
        assertEquals("P", ((String) rows.get(0).get("post_sts")).trim());
        assertTrue(((String) rows.get(0).get("pg_ref")).startsWith("PG"));
        assertTrue(rows.get(0).get("post_dt") != null);

        Map<String, Object> event = jdbc.queryForMap("SELECT EVT_TYP, PNR, CORP_CD, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE PNR = 'HUB100'");
        assertEquals("refund.status_changed", event.get("evt_typ"));
        assertEquals("MRDN", ((String) event.get("corp_cd")).trim());
        String payload = (String) event.get("payload");
        assertTrue(payload.contains("\"refundRef\": \"" + ref + "\"") && payload.contains("\"status\": \"D\"") && payload.contains("\"amount\": \"8620.00\""), payload);

        assertEquals(0, job.run(), "a disbursed refund is not posted again");
        assertEquals(1, ledger(ref).size());
    }

    @Test
    void aRefundApprovedLessThanThirtyMinutesAgoWaits() {
        booking();
        String ref = refFor(false, 0);
        HubFixtures.refund(jdbc, ref, 9_100_100, 100_000, "A", clock.now().minusMinutes(20));

        assertEquals(0, job.run());

        assertEquals("A", ((String) refund(ref).get("sts")).trim());
        assertTrue(ledger(ref).isEmpty());
    }

    @Test
    void onlyApprovedRefundsArePosted() {
        booking();
        String pending = refFor(false, 0);
        String rejected = refFor(false, 1_000);
        HubFixtures.refund(jdbc, pending, 9_100_100, 100_000, "P", clock.now().minusHours(5));
        HubFixtures.refund(jdbc, rejected, 9_100_100, 100_000, "R", clock.now().minusHours(5));

        assertEquals(0, job.run());

        assertTrue(ledger(pending).isEmpty());
        assertTrue(ledger(rejected).isEmpty());
    }

    @Test
    void aPostingThatFailsIsWrittenAsFailedAndRetriedTheNextDay() {
        booking();
        String ref = refFor(true, 0);
        HubFixtures.refund(jdbc, ref, 9_100_100, 250_000, "A", clock.now().minusHours(2));

        assertEquals(1, job.run());

        assertEquals("A", ((String) refund(ref).get("sts")).trim(), "still approved");
        List<Map<String, Object>> rows = ledger(ref);
        assertEquals(1, rows.size());
        assertEquals("F", ((String) rows.get(0).get("post_sts")).trim());
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB100'", Integer.class));

        assertEquals(0, job.run(), "not retried the same day");
        assertEquals("F", ((String) ledger(ref).get(0).get("post_sts")).trim());

        jdbc.update("UPDATE RFND_LDGR SET POST_DT = ? WHERE RFND_REF = ?", Timestamp.valueOf(clock.now().minusHours(25)), ref);
        assertEquals(1, job.run());

        assertEquals("D", ((String) refund(ref).get("sts")).trim());
        rows = ledger(ref);
        assertEquals(1, rows.size(), "the failed row is completed, not duplicated");
        assertEquals("P", ((String) rows.get(0).get("post_sts")).trim());
        assertEquals(250_000L, ((Number) rows.get(0).get("cr_amt")).longValue());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB100' AND EVT_TYP = 'refund.status_changed'", Integer.class));
    }

    @Test
    void aboutThreeInAHundredPostingsFail() {
        int failing = 0;
        for (int i = 0; i < 20_000; i++) {
            if (RefundPostingJob.failsFirstPosting(String.format("RF%08d", 48_000 + i))) {
                failing++;
            }
        }
        assertTrue(failing > 450 && failing < 750, "got " + failing);
        assertFalse(RefundPostingJob.failsFirstPosting(refFor(false, 0)));
    }

    @Test
    void anApprovalWithoutAnUpdateTimeFallsBackToTheRequestTime() {
        booking();
        String ref = refFor(false, 0);
        HubFixtures.refund(jdbc, ref, 9_100_100, 100_000, "A", clock.now().minusHours(3));
        jdbc.update("UPDATE RFND_REQ SET UPD_DT = NULL WHERE RFND_REF = ?", ref);

        assertEquals(1, job.run());

        assertEquals("D", ((String) refund(ref).get("sts")).trim());
    }
}
