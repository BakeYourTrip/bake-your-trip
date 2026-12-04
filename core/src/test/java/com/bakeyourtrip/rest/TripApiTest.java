package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.TestTokens;

class TripApiTest extends RestApiTestBase {

    @Test
    void tripShowsFlightStatusPerSegment() throws Exception {
        mvc.perform(get("/api/v2/trips/K7Q2ZP").with(TestTokens.traveller()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pnr").value("K7Q2ZP"))
                .andExpect(jsonPath("$.corpCd").value("MRDN"))
                .andExpect(jsonPath("$.status").value("HK"))
                .andExpect(jsonPath("$.statusText").value("Confirmed"))
                .andExpect(jsonPath("$.segments.length()").value(2))
                .andExpect(jsonPath("$.segments[0].segId").value(550901))
                .andExpect(jsonPath("$.segments[0].carrier").value("Z1"))
                .andExpect(jsonPath("$.segments[0].flightNo").value("Z1 412"))
                .andExpect(jsonPath("$.segments[0].from").value("DEL"))
                .andExpect(jsonPath("$.segments[0].to").value("BOM"))
                .andExpect(jsonPath("$.segments[0].departure").value("2026-12-04T07:10:00+05:30"))
                .andExpect(jsonPath("$.segments[0].arrival").value("2026-12-04T09:20:00+05:30"))
                .andExpect(jsonPath("$.segments[0].cabin").value("Y"))
                .andExpect(jsonPath("$.segments[0].status").value("HK"))
                .andExpect(jsonPath("$.segments[0].flightStatus.statusCd").value("ONT"))
                .andExpect(jsonPath("$.segments[0].flightStatus.delayMin").value(0))
                .andExpect(jsonPath("$.segments[0].flightStatus.updatedAt").value("2026-11-30T06:00:00+05:30"))
                .andExpect(jsonPath("$.segments[0].latestRefund").doesNotExist());
    }

    @Test
    void delayedFlightAndOpenRefundAreShown() throws Exception {
        mvc.perform(get("/api/v2/trips/R9T5NB").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segments[0].flightStatus.statusCd").value("DLY"))
                .andExpect(jsonPath("$.segments[0].flightStatus.delayMin").value(45))
                .andExpect(jsonPath("$.segments[0].latestRefund.rfndRef").value("RF00048201"))
                .andExpect(jsonPath("$.segments[0].latestRefund.status").value("P"))
                .andExpect(jsonPath("$.segments[0].latestRefund.amount").value("24700.00"))
                .andExpect(jsonPath("$.segments[0].latestRefund.requestedAt").value("2026-11-29T10:15:00+05:30"));
    }

    @Test
    void segmentWithoutFlightStatusHasNone() throws Exception {
        mvc.perform(get("/api/v2/trips/B8N4VF").with(TestTokens.consumer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corpCd").doesNotExist())
                .andExpect(jsonPath("$.segments[0].flightStatus.statusCd").value("ONT"))
                .andExpect(jsonPath("$.segments[1].flightStatus").doesNotExist());
    }

    @Test
    void multiSegmentRefundAppliesToEverySegmentItNames() throws Exception {
        mvc.perform(get("/api/v2/trips/H4P8TY").with(TestTokens.consumer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segments[0].latestRefund.rfndRef").value("RF00048203"))
                .andExpect(jsonPath("$.segments[0].latestRefund.status").value("R"))
                .andExpect(jsonPath("$.segments[1].latestRefund.rfndRef").value("RF00048203"));
    }

    @Test
    void newestRefundWins() throws Exception {
        jdbc.update("INSERT INTO RFND_REQ (RFND_REF, BKG_ID, SEG_IDS, REQ_AMT, PNLTY_AMT, STS, RSN_CD, CLNT_REF, REQ_BY, APPR_BY, REQ_DT, UPD_DT, DEL_FLG) "
                + "VALUES ('RF00048299', 200003, '550904', 100000, 0, 'X', 'VOL', NULL, 'desk', NULL, '2026-11-30 12:00:00', NULL, 'N')");
        mvc.perform(get("/api/v2/trips/R9T5NB").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.segments[0].latestRefund.rfndRef").value("RF00048299"))
                .andExpect(jsonPath("$.segments[0].latestRefund.status").value("X"));
    }

    @Test
    void cancelledFlightIsReported() throws Exception {
        mvc.perform(get("/api/v2/trips/W6H3QC").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.status").value("UN"))
                .andExpect(jsonPath("$.segments[0].status").value("UN"))
                .andExpect(jsonPath("$.segments[0].flightStatus.statusCd").value("CNX"));
    }

    @Test
    void outOfScopeTripIsNotFound() throws Exception {
        mvc.perform(get("/api/v2/trips/B8N4VF").with(TestTokens.traveller()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("not_found"));
        mvc.perform(get("/api/v2/trips/R9T5NB").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/trips/K7Q2ZP").with(TestTokens.travelAdmin()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/trips/K7Q2ZP").with(TestTokens.opsAnalyst()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/trips/ZZZZZZ").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/trips/K7Q2ZP"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void softDeletedRefundIsIgnored() throws Exception {
        jdbc.update("UPDATE RFND_REQ SET DEL_FLG = 'Y' WHERE RFND_REF = 'RF00048201'");
        mvc.perform(get("/api/v2/trips/R9T5NB").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.segments[0].latestRefund").doesNotExist());
    }
}
