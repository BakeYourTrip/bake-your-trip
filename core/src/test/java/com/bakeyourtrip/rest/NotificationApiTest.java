package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.bakeyourtrip.testsupport.TestTokens;

class NotificationApiTest extends RestApiTestBase {

    private static final String BODY = """
            {"channel":"email","to":"rhea@example.com","template":"BOOKING_CONFIRMED","params":{"pnr":"K7Q2ZP","amount":"18450.00"}}""";

    @Test
    void notificationIsWrittenToTheOutbox() throws Exception {
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.channel").value("email"))
                .andExpect(jsonPath("$.to").value("rhea@example.com"))
                .andExpect(jsonPath("$.template").value("BOOKING_CONFIRMED"))
                .andExpect(jsonPath("$.status").value("Q"))
                .andExpect(jsonPath("$.params.pnr").value("K7Q2ZP"));
        org.junit.jupiter.api.Assertions.assertEquals(1,
                jdbc.queryForObject("SELECT count(*) FROM NOTIF_OUTBOX WHERE RCPT = 'rhea@example.com' AND STS = 'Q' "
                        + "AND PARAMS->>'pnr' = 'K7Q2ZP'", Integer.class));
    }

    @Test
    void integrationMayPostToo() throws Exception {
        mvc.perform(post("/api/v2/notifications").with(TestTokens.integration())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"SMS\",\"to\":\"9810010001\",\"template\":\"FLIGHT_DELAYED\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("sms"))
                .andExpect(jsonPath("$.params").doesNotExist());
    }

    @Test
    void requestIsValidated() throws Exception {
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"fax\",\"to\":\"x\",\"template\":\"T\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_channel"));
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"email\",\"to\":\"\",\"template\":\"T\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_recipient"));
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"email\",\"to\":\"a@b.c\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_template"));
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON).content("not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void outboxListsNewestFirstWithPaging() throws Exception {
        for (String to : new String[] {"a@example.com", "b@example.com", "c@example.com"}) {
            mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"channel\":\"email\",\"to\":\"" + to + "\",\"template\":\"T1\"}"))
                    .andExpect(status().isCreated());
        }
        mvc.perform(post("/api/v2/notifications").with(TestTokens.supportAgent())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"channel\":\"sms\",\"to\":\"9810010001\",\"template\":\"T2\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v2/notifications/outbox").param("size", "2").with(TestTokens.financeApprover()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].to").value("9810010001"))
                .andExpect(jsonPath("$.items[0].createdAt").isString());
        mvc.perform(get("/api/v2/notifications/outbox").param("channel", "sms").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v2/notifications/outbox").param("size", "500").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyStaffAndIntegrationMayUseNotifications() throws Exception {
        mvc.perform(post("/api/v2/notifications").with(TestTokens.traveller())
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("forbidden"));
        mvc.perform(get("/api/v2/notifications/outbox").with(TestTokens.travelAdmin()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/notifications/outbox").with(TestTokens.opsAnalyst()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/notifications/outbox"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v2/notifications").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }
}
