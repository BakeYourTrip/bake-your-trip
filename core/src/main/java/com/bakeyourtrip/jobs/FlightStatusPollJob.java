package com.bakeyourtrip.jobs;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.FlightStatus;
import com.bakeyourtrip.supplier.FlightStatusService;
import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;

/**
 * Refreshes {@code FLT_STAT} from the hub for flights booked to depart in the next 48 hours, applying (and
 * announcing) every change found. The run stops early when the hub fails several times in a row.
 */
@Component
public class FlightStatusPollJob {

    private static final Logger LOG = LoggerFactory.getLogger(FlightStatusPollJob.class);
    static final int HORIZON_HOURS = 48;
    static final int CONSECUTIVE_FAILURES_BEFORE_GIVING_UP = 3;

    private final JdbcTemplate jdbc;
    private final AirlineHubClient hub;
    private final FlightStatusService flights;
    private final BusinessClock clock;
    private final boolean enabled;
    private final Counter checked;
    private final Counter changed;
    private final Counter errors;
    private final AtomicBoolean running = new AtomicBoolean();

    public FlightStatusPollJob(JdbcTemplate jdbc, AirlineHubClient hub, FlightStatusService flights, BusinessClock clock,
            MeterRegistry meters, @Value("${byt.jobs.enabled:true}") boolean enabled) {
        this.jdbc = jdbc;
        this.hub = hub;
        this.flights = flights;
        this.clock = clock;
        this.enabled = enabled;
        this.checked = meters.counter("byt.job.flight_status_poll", "outcome", "checked");
        this.changed = meters.counter("byt.job.flight_status_poll", "outcome", "changed");
        this.errors = meters.counter("byt.job.flight_status_poll", "outcome", "error");
    }

    @Scheduled(cron = "${byt.jobs.flight-status-poll.cron:0 */10 * * * *}")
    void scheduled() {
        if (enabled) {
            run();
        }
    }

    /** One pass; returns the number of flights whose status changed. */
    public int run() {
        if (!running.compareAndSet(false, true)) {
            return 0;
        }
        MDC.put("channel", "job");
        MDC.put("operation", "flight-status-poll");
        int changes = 0;
        int failures = 0;
        try {
            LocalDateTime now = clock.now();
            List<Map<String, Object>> flightsToCheck = jdbc.queryForList("""
                    SELECT DISTINCT s.CARR_CD, s.FLT_NO, CAST(s.DEP_DT AS date) AS DEP_DATE
                      FROM BKG_SEG s JOIN BKG_HDR h ON h.BKG_ID = s.BKG_ID
                     WHERE s.DEP_DT >= ? AND s.DEP_DT < ? AND s.SEG_STAT_CD IN ('HK', 'TK') AND h.DEL_FLG = 'N'
                     ORDER BY 3, 1, 2
                    """, Timestamp.valueOf(now), Timestamp.valueOf(now.plusHours(HORIZON_HOURS)));
            for (Map<String, Object> row : flightsToCheck) {
                String carrier = ((String) row.get("CARR_CD")).trim();
                String flightNo = (String) row.get("FLT_NO");
                LocalDate date = ((java.sql.Date) row.get("DEP_DATE")).toLocalDate();
                try {
                    FlightStatus status = hub.flightStatus(carrier, flightNo, date);
                    checked.increment();
                    failures = 0;
                    var outcome = flights.apply(carrier, flightNo, date, status.statusCd(), status.delayMin(), clock.now());
                    if (outcome.result() == FlightStatusService.Result.APPLIED) {
                        changes++;
                        changed.increment();
                    }
                } catch (HubUnavailableException e) {
                    errors.increment();
                    failures++;
                    LOG.warn("hub did not answer a flight status request", kv("flight", flightNo), kv("reason", e.getMessage()));
                    if (failures >= CONSECUTIVE_FAILURES_BEFORE_GIVING_UP) {
                        LOG.warn("flight status poll stopped early: the hub keeps failing");
                        break;
                    }
                } catch (HubRejectedException e) {
                    errors.increment();
                    LOG.warn("hub refused a flight status request", kv("flight", flightNo), kv("code", e.code()));
                } catch (RuntimeException e) {
                    errors.increment();
                    LOG.error("flight status could not be applied", kv("flight", flightNo), e);
                }
            }
            if (!flightsToCheck.isEmpty()) {
                LOG.info("flight status poll finished", kv("flights", flightsToCheck.size()), kv("changed", changes));
            }
        } finally {
            MDC.remove("channel");
            MDC.remove("operation");
            running.set(false);
        }
        return changes;
    }
}
