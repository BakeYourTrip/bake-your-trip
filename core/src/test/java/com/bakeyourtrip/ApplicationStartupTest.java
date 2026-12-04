package com.bakeyourtrip;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.bakeyourtrip.testsupport.AbstractDbTest;
import com.bakeyourtrip.testsupport.TestTokens;

class ApplicationStartupTest extends AbstractDbTest {

    @Autowired
    MockMvc mvc;

    @Test
    void healthIsUpWithoutAToken() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void restRequiresAToken() throws Exception {
        mvc.perform(get("/api/v2/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("unauthorized"))
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void anInvalidTokenIsRejected() throws Exception {
        mvc.perform(get("/api/v2/bookings").header("Authorization", "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("unauthorized"));
    }

    @Test
    void unknownRouteIsNotFoundForASignedInCaller() throws Exception {
        mvc.perform(get("/api/v2/nothing-here").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("not_found"));
    }

    @Test
    void apiExceptionsBecomeProblemDetails() throws Exception {
        mvc.perform(get("/api/v2/_probe/missing").with(TestTokens.traveller()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:byt:problem:not_found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Booking ZZZZZZ not found"))
                .andExpect(jsonPath("$.code").value("not_found"));
    }

    @Test
    void callerIsReadFromTheToken() throws Exception {
        mvc.perform(get("/api/v2/_probe/whoami").with(TestTokens.travelAdmin("CRST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corpCd").value("CRST"))
                .andExpect(jsonPath("$.roles", hasItems("travel_admin")))
                .andExpect(jsonPath("$.staff").value(false));
        mvc.perform(get("/api/v2/_probe/whoami").with(TestTokens.integration()))
                .andExpect(jsonPath("$.staff").value(true));
    }

    @Test
    void realmRolesMapToAuthorities() throws Exception {
        mvc.perform(get("/api/v2/_probe/finance").with(TestTokens.traveller()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("forbidden"));
        mvc.perform(get("/api/v2/_probe/finance").with(TestTokens.financeApprover()))
                .andExpect(status().isOk());
    }

    @Test
    void everyResponseHasARequestId() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(header().string("X-Request-Id", not(emptyOrNullString())));
        mvc.perform(get("/actuator/health").header("X-Request-Id", "req-123.abc"))
                .andExpect(header().string("X-Request-Id", equalTo("req-123.abc")));
        mvc.perform(get("/api/v2/bookings").header("X-Request-Id", "bad id with spaces"))
                .andExpect(header().string("X-Request-Id", not(equalTo("bad id with spaces"))));
    }
}
