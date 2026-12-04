package com.bakeyourtrip.supplier;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpAirlineHubClientTest {

    private WireMockServer hub;
    private HttpAirlineHubClient client;

    @BeforeEach
    void start() {
        hub = new WireMockServer(options().dynamicPort());
        hub.start();
        client = new HttpAirlineHubClient("http://localhost:" + hub.port(), "hub-test-key", 500, new ObjectMapper());
    }

    @AfterEach
    void stop() {
        hub.stop();
    }

    @Test
    void readsFlightStatusAndSendsTheKey() {
        hub.stubFor(get(urlEqualTo("/hub/v1/flights/Z1/Z1%20412/2026-12-04"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("{\"statusCd\":\"DLY\",\"delayMin\":95}")));

        FlightStatus status = client.flightStatus("Z1", "Z1 412", LocalDate.of(2026, 12, 4));

        assertEquals("DLY", status.statusCd());
        assertEquals(95, status.delayMin());
        hub.verify(getRequestedFor(urlEqualTo("/hub/v1/flights/Z1/Z1%20412/2026-12-04")).withHeader("X-Hub-Key", equalTo("hub-test-key")));
    }

    @Test
    void cancellationSendsCarrierTicketAndSegment() {
        hub.stubFor(post(urlEqualTo("/hub/v1/cancellations"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("{\"reference\":\"CX12345678\",\"detail\":\"cancelled\"}")));

        HubResult result = client.cancel("Z1", "9012345678901", "550901");

        assertEquals("CX12345678", result.reference());
        assertEquals("cancelled", result.detail());
        hub.verify(postRequestedFor(urlEqualTo("/hub/v1/cancellations"))
                .withHeader("X-Hub-Key", equalTo("hub-test-key"))
                .withRequestBody(equalToJson("{\"carrier\":\"Z1\",\"ticketNo\":\"9012345678901\",\"segment\":\"550901\"}")));
    }

    @Test
    void refundSendsTheAmountInPaise() {
        hub.stubFor(post(urlEqualTo("/hub/v1/refunds")).willReturn(aResponse().withBody("{\"reference\":\"RF1\"}")));

        HubResult result = client.refund("Z2", "9021234567890", 862000);

        assertEquals("RF1", result.reference());
        assertNull(result.detail());
        hub.verify(postRequestedFor(urlEqualTo("/hub/v1/refunds"))
                .withRequestBody(equalToJson("{\"carrier\":\"Z2\",\"ticketNo\":\"9021234567890\",\"amountPaise\":862000}")));
    }

    @Test
    void reissueSendsTheNewFlightAndDate() {
        hub.stubFor(post(urlEqualTo("/hub/v1/reissues")).willReturn(aResponse().withBody("{\"reference\":\"RI9\"}")));

        client.reissue("Z1", "9012345678901", "Z1 418", LocalDate.of(2026, 12, 6));

        hub.verify(postRequestedFor(urlEqualTo("/hub/v1/reissues"))
                .withRequestBody(equalToJson("{\"carrier\":\"Z1\",\"ticketNo\":\"9012345678901\",\"newFlightNo\":\"Z1 418\",\"newDate\":\"2026-12-06\"}")));
    }

    @Test
    void aClientErrorIsARejectionWithTheHubsCode() {
        hub.stubFor(post(urlEqualTo("/hub/v1/refunds")).willReturn(aResponse().withStatus(422)
                .withHeader("Content-Type", "application/json").withBody("{\"code\":\"RF-120\",\"message\":\"Ticket not refundable\"}")));

        HubRejectedException e = assertThrows(HubRejectedException.class, () -> client.refund("Z1", "9999000000001", 100));

        assertEquals("RF-120", e.code());
        assertEquals("Ticket not refundable", e.getMessage());
    }

    @Test
    void aClientErrorWithoutABodyStillCarriesTheStatus() {
        hub.stubFor(post(urlEqualTo("/hub/v1/cancellations")).willReturn(aResponse().withStatus(404)));

        HubRejectedException e = assertThrows(HubRejectedException.class, () -> client.cancel("Z1", "1", "1"));

        assertEquals("HTTP-404", e.code());
    }

    @Test
    void serviceUnavailableMeansTheHubIsUnavailable() {
        hub.stubFor(post(urlEqualTo("/hub/v1/cancellations")).willReturn(aResponse().withStatus(503)));

        assertThrows(HubUnavailableException.class, () -> client.cancel("Z3", "9031234567890", "1"));
    }

    @Test
    void otherServerErrorsAreUnavailableToo() {
        hub.stubFor(get(urlEqualTo("/hub/v1/flights/Z1/Z1%20412/2026-12-04")).willReturn(aResponse().withStatus(502)));

        assertThrows(HubUnavailableException.class, () -> client.flightStatus("Z1", "Z1 412", LocalDate.of(2026, 12, 4)));
    }

    @Test
    void aSlowHubTimesOut() {
        hub.stubFor(post(urlEqualTo("/hub/v1/refunds")).willReturn(aResponse().withStatus(200).withBody("{}").withFixedDelay(1500)));

        assertThrows(HubUnavailableException.class, () -> client.refund("Z1", "9012345678901", 100));
    }

    @Test
    void anUnreachableHubIsUnavailable() {
        int port = hub.port();
        hub.stop();
        HttpAirlineHubClient unreachable = new HttpAirlineHubClient("http://localhost:" + port, "k", 500, new ObjectMapper());

        assertThrows(HubUnavailableException.class, () -> unreachable.flightStatus("Z1", "Z1 412", LocalDate.of(2026, 12, 4)));
    }

    @Test
    void aFlightStatusWithoutAStatusIsUnavailable() {
        hub.stubFor(get(urlEqualTo("/hub/v1/flights/Z1/Z1%20412/2026-12-04")).willReturn(aResponse().withBody("{}")));

        assertThrows(HubUnavailableException.class, () -> client.flightStatus("Z1", "Z1 412", LocalDate.of(2026, 12, 4)));
    }
}
