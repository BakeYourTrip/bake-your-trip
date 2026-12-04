package com.bakeyourtrip.testsupport;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.FlightStatus;
import com.bakeyourtrip.supplier.HubResult;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Base for SOAP tests: the application on a random port, "today" fixed at 2026-12-01 (India time), a mocked airline hub that
 * accepts everything unless a test says otherwise, and a clean set of fixtures before and after each test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "byt.clock-date=2026-12-01")
public abstract class AbstractSoapTest extends AbstractDbTest {

    @LocalServerPort
    protected int port;

    @MockBean
    protected AirlineHubClient hub;

    protected SoapClient soap;
    protected SoapFixture fixture;

    @BeforeEach
    void soapSetUp() {
        soap = new SoapClient(port);
        fixture = new SoapFixture(jdbc);
        fixture.clean();
        fixture.traveller();
        when(hub.flightStatus(anyString(), anyString(), any(LocalDate.class))).thenReturn(new FlightStatus("ONT", 0));
        when(hub.cancel(anyString(), anyString(), anyString())).thenReturn(new HubResult("CX1", "cancelled"));
        when(hub.refund(anyString(), anyString(), anyLong())).thenReturn(new HubResult("RF1", "refunded"));
        when(hub.reissue(anyString(), anyString(), anyString(), any(LocalDate.class))).thenReturn(new HubResult("9019999999999", "reissued"));
    }

    @AfterEach
    void soapTearDown() {
        fixture.clean();
    }
}
