package com.bakeyourtrip.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.bakeyourtrip.supplier.HubFixtures;
import com.bakeyourtrip.supplier.HubFixtures.Seg;
import com.bakeyourtrip.testsupport.AbstractDbTest;

class ReportingRefreshJobTest extends AbstractDbTest {

    @Autowired
    ReportingRefreshJob job;

    @AfterEach
    void clean() {
        HubFixtures.remove(jdbc, 9_100_300);
        job.run();
    }

    private long reportedBookings(String pnr) throws Exception {
        try (Connection c = opsReadonlyConnection(); Statement s = c.createStatement();
                ResultSet rs = s.executeQuery("SELECT count(*) FROM BKG_HDR WHERE PNR = '" + pnr + "'")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void refreshesEveryViewAndAdvancesTheLog() throws Exception {
        Timestamp before = jdbc.queryForObject("SELECT max(REFRESHED_AT) FROM rpt.RPT_REFRESH_LOG", Timestamp.class);
        HubFixtures.booking(jdbc, 9_100_300, "HUB300", "MRDN", "HK", List.of(new Seg(9_100_301, 1, "Z1", "Z1 412", LocalDateTime.of(2026, 12, 10, 7, 10), "HK")));
        assertEquals(0, reportedBookings("HUB300"), "the reporting copy lags until the next refresh");

        assertTrue(job.run());

        assertEquals(1, reportedBookings("HUB300"));
        Timestamp after = jdbc.queryForObject("SELECT max(REFRESHED_AT) FROM rpt.RPT_REFRESH_LOG", Timestamp.class);
        assertTrue(after.after(before), "log advanced from " + before + " to " + after);
        assertEquals(12, ReportingRefreshJob.VIEWS.size());
    }

    @Test
    void theLogGetsOneRowPerRefresh() {
        int rows = jdbc.queryForObject("SELECT count(*) FROM rpt.RPT_REFRESH_LOG", Integer.class);

        assertTrue(job.run());
        assertTrue(job.run());

        assertEquals(rows + 2, jdbc.queryForObject("SELECT count(*) FROM rpt.RPT_REFRESH_LOG", Integer.class));
    }
}
