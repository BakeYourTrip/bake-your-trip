package com.bakeyourtrip.webhook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.testsupport.AbstractDbTest;
import com.bakeyourtrip.testsupport.TestTokens;

@Transactional
class WebhookSubscriptionApiTest extends AbstractDbTest {

    private static final String BASE = "/api/v2/webhooks/subscriptions";
    private static final String NEW = "{\"url\":\"http://desk:8000/hooks/byt\",\"events\":[\"flight.disrupted\",\"refund.status_changed\"]}";

    @Autowired
    MockMvc mvc;

    private String create(String body, RequestPostProcessor caller) throws Exception {
        return mvc.perform(post(BASE).with(caller).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void integrationCreatesASubscriptionAndSeesTheGeneratedSecretOnce() throws Exception {
        String json = create(NEW, TestTokens.integration());

        String id = JsonPath.read(json, "$.id");
        String secret = JsonPath.read(json, "$.secret");
        assertEquals(64, secret.length());
        assertEquals("service-account-byt-integration", JsonPath.read(json, "$.owner"));
        assertEquals(secret, jdbc.queryForObject("SELECT SECRET FROM WEBHOOK_SUB WHERE SUB_ID = ?", String.class, id));
        assertEquals("flight.disrupted,refund.status_changed", jdbc.queryForObject("SELECT EVENTS FROM WEBHOOK_SUB WHERE SUB_ID = ?", String.class, id));

        mvc.perform(get(BASE).with(TestTokens.integration()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id))
                .andExpect(jsonPath("$.items[0].secret").doesNotExist())
                .andExpect(jsonPath("$.items[0].events[0]").value("flight.disrupted"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void aSuppliedSecretIsKept() throws Exception {
        String json = create("{\"url\":\"https://example.test/h\",\"events\":[\"booking.updated\"],\"secret\":\"my-secret\"}", TestTokens.integration());

        assertEquals("my-secret", JsonPath.read(json, "$.secret"));
    }

    @Test
    void otherRolesAreRefused() throws Exception {
        for (RequestPostProcessor caller : new RequestPostProcessor[] {TestTokens.traveller(), TestTokens.travelAdmin(),
            TestTokens.supportAgent(), TestTokens.supportSupervisor(), TestTokens.financeApprover(), TestTokens.opsAnalyst()}) {
            mvc.perform(post(BASE).with(caller).contentType(MediaType.APPLICATION_JSON).content(NEW)).andExpect(status().isForbidden());
            mvc.perform(get(BASE).with(caller)).andExpect(status().isForbidden());
            mvc.perform(delete(BASE + "/sub_X").with(caller)).andExpect(status().isForbidden());
            mvc.perform(get(BASE + "/sub_X/deliveries").with(caller)).andExpect(status().isForbidden());
        }
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidSubscriptionsAreRefused() throws Exception {
        for (String body : new String[] {"{\"events\":[\"booking.updated\"]}", "{\"url\":\"ftp://x/y\",\"events\":[\"booking.updated\"]}",
            "{\"url\":\"not a url\",\"events\":[\"booking.updated\"]}", "{\"url\":\"http://x/y\",\"events\":[]}",
            "{\"url\":\"http://x/y\",\"events\":[\"booking.deleted\"]}", "{\"url\":\"http://x/y\"}"}) {
            mvc.perform(post(BASE).with(TestTokens.integration()).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("invalid_subscription"));
        }
    }

    @Test
    void deleteStopsTheSubscriptionAndKeepsItsHistory() throws Exception {
        String id = JsonPath.read(create(NEW, TestTokens.integration()), "$.id");

        mvc.perform(delete(BASE + "/" + id).with(TestTokens.integration())).andExpect(status().isNoContent());

        assertEquals("N", jdbc.queryForObject("SELECT ACTV_FLG FROM WEBHOOK_SUB WHERE SUB_ID = ?", String.class, id).trim());
        mvc.perform(get(BASE).with(TestTokens.integration())).andExpect(jsonPath("$.total").value(0));
        mvc.perform(delete(BASE + "/" + id).with(TestTokens.integration())).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/" + id + "/deliveries").with(TestTokens.integration())).andExpect(status().isOk());
    }

    @Test
    void deliveriesListEveryAttemptNewestFirst() throws Exception {
        String id = JsonPath.read(create(NEW, TestTokens.integration()), "$.id");
        jdbc.update("INSERT INTO WEBHOOK_EVT (EVT_ID, EVT_TYP, PNR, CORP_CD, PAYLOAD, CRT_DT) VALUES ('evt_API000000001', 'flight.disrupted', 'K7Q2ZP', 'MRDN', '{}'::jsonb, now())");
        jdbc.update("INSERT INTO WEBHOOK_DLVRY (EVT_ID, SUB_ID, ATTEMPT, HTTP_STS, DUR_MS, STS, NEXT_TRY, CRT_DT) VALUES ('evt_API000000001', ?, 1, 500, 40, 'F', NULL, now())", id);
        jdbc.update("INSERT INTO WEBHOOK_DLVRY (EVT_ID, SUB_ID, ATTEMPT, HTTP_STS, DUR_MS, STS, NEXT_TRY, CRT_DT) VALUES ('evt_API000000001', ?, 2, NULL, 2001, 'R', now(), now())", id);

        mvc.perform(get(BASE + "/" + id + "/deliveries").with(TestTokens.integration()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].attempt").value(2))
                .andExpect(jsonPath("$.items[0].status").value("R"))
                .andExpect(jsonPath("$.items[0].httpStatus").doesNotExist())
                .andExpect(jsonPath("$.items[0].eventType").value("flight.disrupted"))
                .andExpect(jsonPath("$.items[1].httpStatus").value(500));
        mvc.perform(get(BASE + "/sub_UNKNOWN/deliveries").with(TestTokens.integration())).andExpect(status().isNotFound());
    }
}
