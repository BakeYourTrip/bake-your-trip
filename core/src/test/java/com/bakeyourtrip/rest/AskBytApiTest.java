package com.bakeyourtrip.rest;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.bakeyourtrip.testsupport.TestTokens;
import com.github.tomakehurst.wiremock.WireMockServer;

class AskBytApiTest extends RestApiTestBase {

    private static final String BEARER = "Bearer test-token";
    private static WireMockServer desk;

    @BeforeAll
    static void startDesk() {
        desk = new WireMockServer(options().dynamicPort());
        desk.start();
    }

    @AfterAll
    static void stopDesk() {
        desk.stop();
    }

    @BeforeEach
    void resetDesk() {
        desk.resetAll();
    }

    private void setParam(String name, String value) {
        jdbc.update("UPDATE APP_PARAM SET PARAM_VAL = ? WHERE PARAM_NM = ?", value, name);
    }

    private void useDesk(String mode) {
        setParam("ASK_BYT_DESK_URL", "http://localhost:" + desk.port());
        setParam("ASK_BYT_MODE", mode);
    }

    private org.springframework.test.web.servlet.ResultActions ask(String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/v1/askbyt").with(TestTokens.traveller())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void legacyAnswersWhenAtLeastTwoKeywordsMatch() throws Exception {
        ask("{\"question\":\"I want to cancel booking and get a refund, what is the refund status?\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("legacy"))
                .andExpect(jsonPath("$.matchedId").value(1))
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.startsWith("You can cancel a booking from My trips")));
    }

    @Test
    void legacyPicksTheEntryWithMostHits() throws Exception {
        ask("{\"question\":\"How long does my REFUND take? I need my money back and the refund time\"}")
                .andExpect(jsonPath("$.matchedId").value(2));
        ask("{\"question\":\"Web check-in and the boarding pass please\"}")
                .andExpect(jsonPath("$.matchedId").value(4));
    }

    @Test
    void legacyApologisesBelowTwoHits() throws Exception {
        ask("{\"question\":\"refund?\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Sorry, I can't help with that. Please contact BYT care."))
                .andExpect(jsonPath("$.source").value("legacy"))
                .andExpect(jsonPath("$.matchedId").doesNotExist());
        ask("{\"question\":\"tell me a joke\"}")
                .andExpect(jsonPath("$.answer").value("Sorry, I can't help with that. Please contact BYT care."));
    }

    @Test
    void inactiveEntriesAreIgnored() throws Exception {
        jdbc.update("UPDATE FAQ_KB SET ACTV_FLG = 'N' WHERE FAQ_ID = 1");
        ask("{\"question\":\"I want to cancel booking and get a refund, what is the refund status?\"}")
                .andExpect(jsonPath("$.matchedId").value(2));
    }

    @Test
    void questionIsValidated() throws Exception {
        ask("{\"question\":\"  \"}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_question"));
        ask("{}").andExpect(status().isBadRequest());
        ask("{\"question\":\"" + "x".repeat(1001) + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void anySignedInUserMayAskButAnonymousMayNot() throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/askbyt").with(TestTokens.supportAgent()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"web check-in and boarding pass\"}"))
                .andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/askbyt").with(TestTokens.opsAnalyst()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"web check-in and boarding pass\"}"))
                .andExpect(status().isOk());
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/askbyt").contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"web check-in and boarding pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deskModeForwardsWithTheUsersToken() throws Exception {
        useDesk("desk");
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"answer\":\"Your flight is cancelled; I have requested a refund.\","
                        + "\"actions\":[{\"type\":\"refund_requested\",\"refundRef\":\"RF00048213\"}],\"handoff\":false}")));
        ask("{\"question\":\"My flight got cancelled, can I get my money back?\",\"sessionId\":\"s-81f2\",\"pnr\":\"K7Q2ZP\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("desk"))
                .andExpect(jsonPath("$.answer").value("Your flight is cancelled; I have requested a refund."))
                .andExpect(jsonPath("$.matchedId").doesNotExist());
        desk.verify(postRequestedFor(urlEqualTo("/ask"))
                .withHeader("Authorization", equalTo(BEARER))
                .withHeader("Content-Type", containing("application/json"))
                .withRequestBody(equalToJson("{\"question\":\"My flight got cancelled, can I get my money back?\","
                        + "\"sessionId\":\"s-81f2\",\"pnr\":\"K7Q2ZP\",\"channel\":\"web\"}")));
    }

    @Test
    void deskModeFallsBackOnErrors() throws Exception {
        useDesk("desk");
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(500)));
        ask("{\"question\":\"web check-in and boarding pass\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.matchedId").value(4));
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(200).withBody("{\"handoff\":true}")));
        ask("{\"question\":\"tell me a joke\"}")
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.answer").value("Sorry, I can't help with that. Please contact BYT care."));
    }

    @Test
    void deskModeFallsBackOnTimeout() throws Exception {
        useDesk("desk");
        setParam("ASK_BYT_DESK_TIMEOUT_MS", "300");
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(200)
                .withBody("{\"answer\":\"too late\"}").withFixedDelay(2000)));
        long started = System.nanoTime();
        ask("{\"question\":\"web check-in and boarding pass\"}")
                .andExpect(jsonPath("$.source").value("fallback"))
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.startsWith("Web check-in opens")));
        org.junit.jupiter.api.Assertions.assertTrue(Duration.ofNanos(System.nanoTime() - started).toMillis() < 1800);
    }

    @Test
    void deskModeFallsBackWhenNothingIsConfiguredOrReachable() throws Exception {
        setParam("ASK_BYT_MODE", "desk");
        ask("{\"question\":\"web check-in and boarding pass\"}").andExpect(jsonPath("$.source").value("fallback"));
        setParam("ASK_BYT_DESK_URL", "http://localhost:1");
        ask("{\"question\":\"web check-in and boarding pass\"}").andExpect(jsonPath("$.source").value("fallback"));
    }

    @Test
    void shadowModeAnswersFromLegacyAndSendsACopy() throws Exception {
        useDesk("shadow");
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(200)
                .withBody("{\"answer\":\"desk says hello\"}")));
        ask("{\"question\":\"web check-in and boarding pass\",\"sessionId\":\"s-1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("legacy"))
                .andExpect(jsonPath("$.matchedId").value(4));
        Awaitility.await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> desk.verify(1, postRequestedFor(urlEqualTo("/ask"))
                .withHeader("Authorization", equalTo(BEARER))
                .withRequestBody(equalToJson("{\"question\":\"web check-in and boarding pass\",\"sessionId\":\"s-1\",\"channel\":\"web\"}"))));
    }

    @Test
    void shadowModeSurvivesADeadDesk() throws Exception {
        useDesk("shadow");
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(503)));
        ask("{\"question\":\"web check-in and boarding pass\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("legacy"));
    }

    @Test
    void legacyModeNeverCallsTheDesk() throws Exception {
        setParam("ASK_BYT_DESK_URL", "http://localhost:" + desk.port());
        desk.stubFor(post(urlEqualTo("/ask")).willReturn(aResponse().withStatus(200).withBody("{\"answer\":\"x\"}")));
        ask("{\"question\":\"web check-in and boarding pass\"}").andExpect(jsonPath("$.source").value("legacy"));
        desk.verify(0, postRequestedFor(urlEqualTo("/ask")));
    }
}
