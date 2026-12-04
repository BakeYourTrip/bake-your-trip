package com.bakeyourtrip.reporting;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.sql.Timestamp;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.bakeyourtrip.common.BusinessClock;

/**
 * Refreshes the reporting copies in schema {@code rpt} and records the time in {@code RPT_REFRESH_LOG}, so the
 * reporting role sees production data with a lag of up to one refresh interval.
 */
@Component
public class ReportingRefreshJob {

    private static final Logger LOG = LoggerFactory.getLogger(ReportingRefreshJob.class);

    static final List<String> VIEWS = List.of("AIRLINE_MST", "ARPT_MST", "CORP_ACCT", "ORG_XREF", "PAX_MST", "BKG_HDR",
            "BKG_SEG", "FARE_RL", "RFND_REQ", "RFND_LDGR", "PYMT_TXN", "FLT_STAT");

    private final JdbcTemplate jdbc;
    private final BusinessClock clock;
    private final boolean enabled;
    private final Counter refreshed;
    private final Counter failed;
    private final AtomicBoolean running = new AtomicBoolean();

    public ReportingRefreshJob(JdbcTemplate jdbc, BusinessClock clock, MeterRegistry meters,
            @Value("${byt.jobs.enabled:true}") boolean enabled) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.enabled = enabled;
        this.refreshed = meters.counter("byt.job.rpt_refresh", "outcome", "ok");
        this.failed = meters.counter("byt.job.rpt_refresh", "outcome", "error");
    }

    @Scheduled(cron = "${byt.rpt.refresh-cron:0 */5 * * * *}")
    void scheduled() {
        if (enabled) {
            run();
        }
    }

    /** Runs once at startup so the reporting copy is never older than the application. */
    @EventListener(ApplicationReadyEvent.class)
    void atStartup() {
        if (enabled) {
            Thread thread = new Thread(this::run, "rpt-refresh-startup");
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** Refreshes every view concurrently, then appends a log row. Returns false when a view could not be refreshed. */
    public boolean run() {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        MDC.put("channel", "job");
        MDC.put("operation", "rpt-refresh");
        try {
            for (String view : VIEWS) {
                jdbc.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY rpt." + view);
            }
            jdbc.update("INSERT INTO rpt.RPT_REFRESH_LOG (REFRESHED_AT) VALUES (?)", Timestamp.valueOf(clock.now()));
            refreshed.increment();
            return true;
        } catch (RuntimeException e) {
            failed.increment();
            LOG.error("reporting refresh failed", kv("reason", e.getMessage()));
            return false;
        } finally {
            MDC.remove("channel");
            MDC.remove("operation");
            running.set(false);
        }
    }
}
