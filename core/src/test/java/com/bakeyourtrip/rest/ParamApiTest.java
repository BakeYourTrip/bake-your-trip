package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.bakeyourtrip.testsupport.TestTokens;

class ParamApiTest extends RestApiTestBase {

    @Test
    void supervisorListsTheParameters() throws Exception {
        mvc.perform(get("/api/v2/admin/params").with(TestTokens.supportSupervisor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("ASK_BYT_DESK_TIMEOUT_MS"))
                .andExpect(jsonPath("$[0].value").value("8000"))
                .andExpect(jsonPath("$[1].name").value("ASK_BYT_DESK_URL"))
                .andExpect(jsonPath("$[2].name").value("ASK_BYT_MODE"))
                .andExpect(jsonPath("$[2].value").value("legacy"))
                .andExpect(jsonPath("$[2].updatedBy").value("system"));
    }

    @Test
    void supervisorChangesAParameter() throws Exception {
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_MODE").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"shadow\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("ASK_BYT_MODE"))
                .andExpect(jsonPath("$.value").value("shadow"))
                .andExpect(jsonPath("$.updatedBy").value("supervisor@bakeyourtrip.example"))
                .andExpect(jsonPath("$.updatedAt").isString());
        Assertions.assertEquals("shadow",
                jdbc.queryForObject("SELECT PARAM_VAL FROM APP_PARAM WHERE PARAM_NM = 'ASK_BYT_MODE'", String.class));
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_URL").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"http://desk:8000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value("http://desk:8000"));
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_TIMEOUT_MS").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"3000\"}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_URL").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value").value(""));
    }

    @Test
    void valuesAreValidated() throws Exception {
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_MODE").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"loud\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_value"));
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_TIMEOUT_MS").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_TIMEOUT_MS").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"0\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_DESK_URL").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"ftp://desk\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v2/admin/params/NO_SUCH_PARAM").with(TestTokens.supportSupervisor())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"x\"}"))
                .andExpect(status().isNotFound());
        Assertions.assertEquals("legacy",
                jdbc.queryForObject("SELECT PARAM_VAL FROM APP_PARAM WHERE PARAM_NM = 'ASK_BYT_MODE'", String.class));
    }

    @Test
    void onlySupervisorsMayUseParameters() throws Exception {
        mvc.perform(get("/api/v2/admin/params").with(TestTokens.supportAgent()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("forbidden"));
        mvc.perform(get("/api/v2/admin/params").with(TestTokens.traveller()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/admin/params").with(TestTokens.integration()))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v2/admin/params/ASK_BYT_MODE").with(TestTokens.financeApprover())
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":\"desk\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v2/admin/params"))
                .andExpect(status().isUnauthorized());
    }
}
