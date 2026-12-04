package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.TestTokens;

class RefundQueueApiTest extends RestApiTestBase {

    @Test
    void pendingQueueShowsTheRequest() throws Exception {
        mvc.perform(get("/api/v2/refunds").param("status", "P").with(TestTokens.financeApprover()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].rfndRef").value("RF00048201"))
                .andExpect(jsonPath("$.items[0].pnr").value("R9T5NB"))
                .andExpect(jsonPath("$.items[0].corpCd").value("CRST"))
                .andExpect(jsonPath("$.items[0].segIds[0]").value(550904))
                .andExpect(jsonPath("$.items[0].requestedAmount").value("24700.00"))
                .andExpect(jsonPath("$.items[0].penaltyAmount").value("1100.00"))
                .andExpect(jsonPath("$.items[0].status").value("P"))
                .andExpect(jsonPath("$.items[0].statusText").value("Pending approval"))
                .andExpect(jsonPath("$.items[0].reason").value("VOL"))
                .andExpect(jsonPath("$.items[0].requestedBy").value("desk"))
                .andExpect(jsonPath("$.items[0].requestedAt").value("2026-11-29T10:15:00+05:30"));
    }

    @Test
    void allRequestsArePagedNewestFirst() throws Exception {
        mvc.perform(get("/api/v2/refunds").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(7))
                .andExpect(jsonPath("$.items[0].rfndRef").value("RF00048202"))
                .andExpect(jsonPath("$.items[6].rfndRef").value("RF00048203"));
        mvc.perform(get("/api/v2/refunds").param("size", "3").param("page", "1").with(TestTokens.integration()))
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.page").value(1));
        mvc.perform(get("/api/v2/refunds").param("status", "d").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/api/v2/refunds").param("status", "Q").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_status"));
        mvc.perform(get("/api/v2/refunds").param("size", "101").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void softDeletedRequestsAreHidden() throws Exception {
        jdbc.update("UPDATE RFND_REQ SET DEL_FLG = 'Y' WHERE RFND_REF = 'RF00048201'");
        mvc.perform(get("/api/v2/refunds").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(6));
    }

    @Test
    void approvalMovesPendingToApprovedAndTellsSubscribers() throws Exception {
        mvc.perform(post("/api/v2/refunds/RF00048201/approve").with(TestTokens.financeApprover()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rfndRef").value("RF00048201"))
                .andExpect(jsonPath("$.status").value("A"))
                .andExpect(jsonPath("$.statusText").value("Approved"));
        Map<String, Object> row = jdbc.queryForMap("SELECT STS, APPR_BY, UPD_DT FROM RFND_REQ WHERE RFND_REF = 'RF00048201'");
        Assertions.assertEquals("A", row.get("STS").toString().trim());
        Assertions.assertEquals("finance@bakeyourtrip.example", row.get("APPR_BY"));
        Assertions.assertNotNull(row.get("UPD_DT"));
        List<Map<String, Object>> events = jdbc.queryForList(
                "SELECT EVT_TYP, PNR, CORP_CD, PAYLOAD::text AS PAYLOAD FROM WEBHOOK_EVT WHERE EVT_TYP = 'refund.status_changed'");
        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals("R9T5NB", events.get(0).get("PNR").toString().trim());
        String payload = events.get(0).get("PAYLOAD").toString();
        Assertions.assertTrue(payload.contains("\"refundRef\": \"RF00048201\""), payload);
        Assertions.assertTrue(payload.contains("\"status\": \"A\""), payload);
        Assertions.assertTrue(payload.contains("\"amount\": \"24700.00\""), payload);
    }

    @Test
    void rejectionMovesPendingToRejected() throws Exception {
        mvc.perform(post("/api/v2/refunds/RF00048201/reject").with(TestTokens.supportSupervisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("R"))
                .andExpect(jsonPath("$.statusText").value("Rejected"));
        Assertions.assertEquals("supervisor@bakeyourtrip.example",
                jdbc.queryForObject("SELECT APPR_BY FROM RFND_REQ WHERE RFND_REF = 'RF00048201'", String.class));
    }

    @Test
    void onlyPendingRequestsCanBeDecided() throws Exception {
        mvc.perform(post("/api/v2/refunds/RF00048201/approve").with(TestTokens.financeApprover()))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v2/refunds/RF00048201/reject").with(TestTokens.financeApprover()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("refund_not_pending"));
        mvc.perform(post("/api/v2/refunds/RF00048204/approve").with(TestTokens.financeApprover()))
                .andExpect(status().isConflict());
        Assertions.assertEquals("A",
                jdbc.queryForObject("SELECT STS FROM RFND_REQ WHERE RFND_REF = 'RF00048201'", String.class).trim());
        Assertions.assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM WEBHOOK_EVT WHERE EVT_TYP = 'refund.status_changed'", Integer.class));
        mvc.perform(post("/api/v2/refunds/RF00099999/approve").with(TestTokens.financeApprover()))
                .andExpect(status().isNotFound());
    }

    @Test
    void decisionsAreForFinanceAndSupervisors() throws Exception {
        mvc.perform(post("/api/v2/refunds/RF00048201/approve").with(TestTokens.supportAgent()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v2/refunds/RF00048201/reject").with(TestTokens.integration()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v2/refunds/RF00048201/approve").with(TestTokens.traveller()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v2/refunds/RF00048201/approve"))
                .andExpect(status().isUnauthorized());
        Assertions.assertEquals("P",
                jdbc.queryForObject("SELECT STS FROM RFND_REQ WHERE RFND_REF = 'RF00048201'", String.class).trim());
    }

    @Test
    void queueIsStaffOnly() throws Exception {
        mvc.perform(get("/api/v2/refunds").with(TestTokens.traveller()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/refunds").with(TestTokens.travelAdmin()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/refunds"))
                .andExpect(status().isUnauthorized());
    }
}
