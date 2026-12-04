package com.bakeyourtrip.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.bakeyourtrip.testsupport.TestTokens;

class BookingApiTest extends RestApiTestBase {

    @Test
    void bookingHasTheContractShape() throws Exception {
        mvc.perform(get("/api/v2/bookings/K7Q2ZP").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pnr").value("K7Q2ZP"))
                .andExpect(jsonPath("$.corpCd").value("MRDN"))
                .andExpect(jsonPath("$.paxId").value(100001))
                .andExpect(jsonPath("$.status").value("HK"))
                .andExpect(jsonPath("$.statusText").value("Confirmed"))
                .andExpect(jsonPath("$.channel").value("CORP"))
                .andExpect(jsonPath("$.totalAmount").value("18450.00"))
                .andExpect(jsonPath("$.convenienceFee").value("350.00"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-02T10:14:05+05:30"))
                .andExpect(jsonPath("$.segments.length()").value(2))
                .andExpect(jsonPath("$.segments[0].segId").value(550901))
                .andExpect(jsonPath("$.segments[0].segNo").value(1))
                .andExpect(jsonPath("$.segments[0].carrier").value("Z1"))
                .andExpect(jsonPath("$.segments[0].flightNo").value("Z1 412"))
                .andExpect(jsonPath("$.segments[0].from").value("DEL"))
                .andExpect(jsonPath("$.segments[0].to").value("BOM"))
                .andExpect(jsonPath("$.segments[0].departure").value("2026-12-04T07:10:00+05:30"))
                .andExpect(jsonPath("$.segments[0].arrival").value("2026-12-04T09:20:00+05:30"))
                .andExpect(jsonPath("$.segments[0].fareBasis").value("YFLX"))
                .andExpect(jsonPath("$.segments[0].cabin").value("Y"))
                .andExpect(jsonPath("$.segments[0].baseFare").value("8200.00"))
                .andExpect(jsonPath("$.segments[0].tax").value("1250.00"))
                .andExpect(jsonPath("$.segments[0].status").value("HK"))
                .andExpect(jsonPath("$.segments[0].ticketNo").value("9012345678901"))
                .andExpect(jsonPath("$.segments[1].segNo").value(2));
    }

    @Test
    void consumerBookingHasNoCompany() throws Exception {
        mvc.perform(get("/api/v2/bookings/B8N4VF").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.corpCd").doesNotExist())
                .andExpect(jsonPath("$.channel").value("WEB"))
                .andExpect(jsonPath("$.convenienceFee").value("199.00"));
    }

    @Test
    void pnrLookupIgnoresCase() throws Exception {
        mvc.perform(get("/api/v2/bookings/k7q2zp").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pnr").value("K7Q2ZP"));
    }

    @Test
    void everyResponseCarriesARequestId() throws Exception {
        mvc.perform(get("/api/v2/bookings/K7Q2ZP").with(TestTokens.supportAgent()).header("X-Request-Id", "req-42"))
                .andExpect(header().string("X-Request-Id", "req-42"));
    }

    @Test
    void listIsPagedNewestFirstAndIncludesSegments() throws Exception {
        mvc.perform(get("/api/v2/bookings").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.total").value(12))
                .andExpect(jsonPath("$.items.length()").value(12))
                .andExpect(jsonPath("$.items[0].pnr").value("N9S5DB"))
                .andExpect(jsonPath("$.items[0].segments.length()").value(1))
                .andExpect(jsonPath("$.items[11].pnr").value("K7Q2ZP"))
                .andExpect(jsonPath("$.items[11].segments.length()").value(2));
        mvc.perform(get("/api/v2/bookings").param("size", "5").param("page", "2").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.total").value(12));
    }

    @Test
    void pagingIsValidated() throws Exception {
        mvc.perform(get("/api/v2/bookings").param("size", "101").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("invalid_paging"))
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/v2/bookings").param("size", "0").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v2/bookings").param("page", "-1").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v2/bookings").param("size", "100").with(TestTokens.supportAgent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void filtersNarrowTheList() throws Exception {
        mvc.perform(get("/api/v2/bookings").param("corpCd", "MRDN").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/api/v2/bookings").param("corpCd", "mrdn").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/api/v2/bookings").param("paxId", "100008").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/api/v2/bookings").param("status", "XX").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].pnr").value("D3J7XM"))
                .andExpect(jsonPath("$.items[0].statusText").value("Cancelled"));
        mvc.perform(get("/api/v2/bookings").param("fromDate", "2026-11-15").param("toDate", "2026-11-16")
                .with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].pnr").value("F5L9RG"))
                .andExpect(jsonPath("$.items[1].pnr").value("D3J7XM"));
        mvc.perform(get("/api/v2/bookings").param("corpCd", "CRST").param("status", "HK")
                .with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void badFiltersAreRejected() throws Exception {
        mvc.perform(get("/api/v2/bookings").param("status", "ZZ").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_status"));
        mvc.perform(get("/api/v2/bookings").param("fromDate", "2026-12-01").param("toDate", "2026-11-01")
                .with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_dates"));
        mvc.perform(get("/api/v2/bookings").param("fromDate", "yesterday").with(TestTokens.supportAgent()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void travellerSeesOnlyOwnBookings() throws Exception {
        mvc.perform(get("/api/v2/bookings").with(TestTokens.traveller()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].pnr").value(org.hamcrest.Matchers.containsInAnyOrder("K7Q2ZP", "J7C2LN")));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.consumer()))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].pnr").value(org.hamcrest.Matchers.containsInAnyOrder("B8N4VF", "H4P8TY")));
        mvc.perform(get("/api/v2/bookings/K7Q2ZP").with(TestTokens.traveller()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/bookings/B8N4VF").with(TestTokens.traveller()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("not_found"))
                .andExpect(jsonPath("$.status").value(404));
        // a traveller asking for someone else's pax id gets nothing
        mvc.perform(get("/api/v2/bookings").param("paxId", "100008").with(TestTokens.traveller()))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void travelAdminSeesOnlyTheirCompany() throws Exception {
        mvc.perform(get("/api/v2/bookings").with(TestTokens.travelAdmin()))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/api/v2/bookings").param("corpCd", "MRDN").with(TestTokens.travelAdmin()))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.travelAdmin("CRST")))
                .andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.travelAdmin("KSTL")))
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v2/bookings/K7Q2ZP").with(TestTokens.travelAdmin()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v2/bookings/R9T5NB").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/bookings/B8N4VF").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void travelAdminCannotAskForAnotherCompany() throws Exception {
        mvc.perform(get("/api/v2/bookings").param("corpCd", "CRST").with(TestTokens.travelAdmin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("not_found"));
    }

    @Test
    void integrationAndFinanceSeeEverything() throws Exception {
        mvc.perform(get("/api/v2/bookings").with(TestTokens.integration()))
                .andExpect(jsonPath("$.total").value(12));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.financeApprover()))
                .andExpect(jsonPath("$.total").value(12));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.supportSupervisor()))
                .andExpect(jsonPath("$.total").value(12));
    }

    @Test
    void rolesWithoutBookingAccessSeeNothing() throws Exception {
        mvc.perform(get("/api/v2/bookings").with(TestTokens.opsAnalyst()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v2/bookings/K7Q2ZP").with(TestTokens.opsAnalyst()))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/v2/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/v2/bookings/K7Q2ZP"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void softDeletedBookingsAreHidden() throws Exception {
        jdbc.update("UPDATE BKG_HDR SET DEL_FLG = 'Y' WHERE PNR = 'B8N4VF'");
        mvc.perform(get("/api/v2/bookings/B8N4VF").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/bookings").with(TestTokens.supportAgent()))
                .andExpect(jsonPath("$.total").value(11));
        mvc.perform(get("/api/v2/bookings").with(TestTokens.consumer()))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void unknownPnrIsNotFound() throws Exception {
        mvc.perform(get("/api/v2/bookings/ZZZZZZ").with(TestTokens.supportAgent()))
                .andExpect(status().isNotFound());
    }
}
