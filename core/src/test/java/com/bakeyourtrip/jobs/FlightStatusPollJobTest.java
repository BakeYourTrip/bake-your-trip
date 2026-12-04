package com.bakeyourtrip.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.FlightStatus;
import com.bakeyourtrip.supplier.FlightStatusService;
import com.bakeyourtrip.supplier.HubFixtures;
import com.bakeyourtrip.supplier.HubFixtures.Seg;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.testsupport.AbstractDbTest;

@Transactional
class FlightStatusPollJobTest extends AbstractDbTest {

    @Autowired
    FlightStatusService flights;
    @Autowired
    BusinessClock clock;

    private FlightStatusPollJob job(AirlineHubClient hub) {
        return new FlightStatusPollJob(jdbc, hub, flights, clock, new SimpleMeterRegistry(), true);
    }

    private Set<String> eventTypes(String pnr) {
        return new TreeSet<>(jdbc.queryForList("SELECT EVT_TYP FROM WEBHOOK_EVT WHERE PNR = ?", String.class, pnr));
    }

    @Test
    void appliesWhatTheHubReportsForDeparturesInTheNext48Hours() {
        LocalDateTime tomorrow = clock.now().plusHours(24);
        HubFixtures.booking(jdbc, 9_100_200, "HUB200", "MRDN", "HK", List.of(new Seg(9_100_201, 1, "Z1", "Z1 412", tomorrow, "HK")));
        AirlineHubClient hub = mock(AirlineHubClient.class);
        when(hub.flightStatus(eq("Z1"), eq("Z1 412"), eq(tomorrow.toLocalDate()))).thenReturn(new FlightStatus("CNX", 0));

        int changes = job(hub).run();

        assertEquals(1, changes);
        assertEquals("UN", jdbc.queryForObject("SELECT SEG_STAT_CD FROM BKG_SEG WHERE SEG_ID = 9100201", String.class).trim());
        assertEquals("UN", jdbc.queryForObject("SELECT BKG_STAT_CD FROM BKG_HDR WHERE BKG_ID = 9100200", String.class).trim());
        assertEquals("CNX", jdbc.queryForObject("SELECT STS_CD FROM FLT_STAT WHERE FLT_NO = 'Z1 412' AND DEP_DATE = ?", String.class,
                java.sql.Date.valueOf(tomorrow.toLocalDate())).trim());
        assertEquals(Set.of("booking.updated", "flight.disrupted"), eventTypes("HUB200"));
    }

    @Test
    void aFlightWhoseStatusHasNotChangedEmitsNothingTheSecondTime() {
        LocalDateTime soon = clock.now().plusHours(6);
        HubFixtures.booking(jdbc, 9_100_210, "HUB210", "MRDN", "HK", List.of(new Seg(9_100_211, 1, "Z1", "Z1 412", soon, "HK")));
        AirlineHubClient hub = mock(AirlineHubClient.class);
        when(hub.flightStatus(any(), any(), any())).thenReturn(new FlightStatus("DLY", 30));
        FlightStatusPollJob job = job(hub);

        assertEquals(1, job.run());
        int emitted = jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB210'", Integer.class);
        assertEquals(0, job.run());

        assertEquals(1, emitted);
        assertEquals(emitted, jdbc.queryForObject("SELECT count(*) FROM WEBHOOK_EVT WHERE PNR = 'HUB210'", Integer.class));
    }

    @Test
    void flightsBeyond48HoursAndFlownOnesAreNotPolled() {
        HubFixtures.booking(jdbc, 9_100_220, "HUB220", "MRDN", "HK", List.of(
                new Seg(9_100_221, 1, "Z1", "Z1 412", clock.now().plusHours(72), "HK"),
                new Seg(9_100_222, 2, "Z1", "Z1 417", clock.now().minusHours(5), "HK"),
                new Seg(9_100_223, 3, "Z1", "Z1 418", clock.now().plusHours(3), "XX")));
        AirlineHubClient hub = mock(AirlineHubClient.class);

        assertEquals(0, job(hub).run());

        verify(hub, never()).flightStatus(any(), eq("Z1 412"), any());
        verify(hub, never()).flightStatus(any(), eq("Z1 417"), any());
        verify(hub, never()).flightStatus(any(), eq("Z1 418"), any());
    }

    @Test
    void stopsEarlyWhenTheHubKeepsFailing() {
        HubFixtures.booking(jdbc, 9_100_230, "HUB230", "MRDN", "HK", List.of(
                new Seg(9_100_231, 1, "Z1", "Z1 401", clock.now().plusHours(2), "HK"),
                new Seg(9_100_232, 2, "Z1", "Z1 402", clock.now().plusHours(3), "HK"),
                new Seg(9_100_233, 3, "Z1", "Z1 403", clock.now().plusHours(4), "HK"),
                new Seg(9_100_234, 4, "Z1", "Z1 404", clock.now().plusHours(5), "HK"),
                new Seg(9_100_235, 5, "Z1", "Z1 405", clock.now().plusHours(6), "HK")));
        AirlineHubClient hub = mock(AirlineHubClient.class);
        when(hub.flightStatus(any(), any(), any())).thenThrow(new HubUnavailableException("down"));

        assertEquals(0, job(hub).run());

        verify(hub, times(3)).flightStatus(any(), any(), any());
        assertEquals("HK", jdbc.queryForObject("SELECT SEG_STAT_CD FROM BKG_SEG WHERE SEG_ID = 9100231", String.class).trim());
    }
}
