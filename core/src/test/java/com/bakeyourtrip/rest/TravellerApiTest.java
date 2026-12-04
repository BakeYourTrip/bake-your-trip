package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.TestTokens;

class TravellerApiTest extends RestApiTestBase {

    @Test
    void travellerHasTheCompanyOfTheirOrganisation() throws Exception {
        mvc.perform(get("/api/v2/travellers/100001").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paxId").value(100001))
                .andExpect(jsonPath("$.firstName").value("Rhea"))
                .andExpect(jsonPath("$.lastName").value("Menon"))
                .andExpect(jsonPath("$.email").value("traveller@meridianbank.example"))
                .andExpect(jsonPath("$.mobile").value("9810010001"))
                .andExpect(jsonPath("$.corpCd").value("MRDN"));
        mvc.perform(get("/api/v2/travellers/100004").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.corpCd").value("CRST"));
    }

    @Test
    void consumerHasNoCompany() throws Exception {
        mvc.perform(get("/api/v2/travellers/100008").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corpCd").doesNotExist());
    }

    @Test
    void expiredCrossReferenceResolvesToNoCompany() throws Exception {
        Integer legacy = jdbc.queryForObject("SELECT ORG_ID FROM ORG_XREF WHERE SRC_SYS = 'LEGACY' AND CORP_CD = 'MRDN'", Integer.class);
        jdbc.update("UPDATE PAX_MST SET ORG_ID = ? WHERE PAX_ID = 100002", legacy);
        mvc.perform(get("/api/v2/travellers/100002").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corpCd").doesNotExist());
    }

    @Test
    void softDeletedTravellerIsNotFound() throws Exception {
        mvc.perform(get("/api/v2/travellers/100010").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers").param("email", "meera.pillai@example.com").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
    }

    @Test
    void lookupByEmailIgnoresCase() throws Exception {
        mvc.perform(get("/api/v2/travellers").param("email", "Rohan.Gupta@Example.com").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paxId").value(100009));
    }

    @Test
    void emailIsRequiredAndMustMatch() throws Exception {
        mvc.perform(get("/api/v2/travellers").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("missing_parameter"));
        mvc.perform(get("/api/v2/travellers").param("email", "nobody@example.com").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers/999999").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
    }

    @Test
    void travellerSeesOnlyThemselves() throws Exception {
        mvc.perform(get("/api/v2/travellers/100001").with(TestTokens.traveller()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/travellers/100002").with(TestTokens.traveller()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers").param("email", "traveller@meridianbank.example").with(TestTokens.traveller()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/travellers").param("email", "asha.sharma@example.com").with(TestTokens.traveller()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers/100008").with(TestTokens.consumer()))
                .andExpect(status().isOk());
    }

    @Test
    void travelAdminSeesOnlyTheirCompanyTravellers() throws Exception {
        mvc.perform(get("/api/v2/travellers/100001").with(TestTokens.travelAdmin()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/travellers/100003").with(TestTokens.travelAdmin()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/travellers/100004").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers/100008").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers").param("email", "tara.nair@crestlinepharma.example").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers").param("email", "tara.nair@crestlinepharma.example").with(TestTokens.travelAdmin("CRST")))
                .andExpect(status().isOk());
    }

    @Test
    void otherRolesAndAnonymousAreTurnedAway() throws Exception {
        mvc.perform(get("/api/v2/travellers/100001").with(TestTokens.opsAnalyst()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/travellers/100001"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v2/travellers/100001").with(TestTokens.financeApprover()))
                .andExpect(status().isOk());
    }
}
