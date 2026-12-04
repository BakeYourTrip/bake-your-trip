package com.bakeyourtrip.testsupport;

import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.security.Caller;

/** Endpoints that exist only in tests, for the security chain and the error handler. */
@RestController
@RequestMapping("/api/v2/_probe")
public class ProbeController {

    @GetMapping("/whoami")
    Map<String, Object> whoami() {
        Caller c = Caller.current();
        return Map.of("sub", c.sub(), "username", String.valueOf(c.username()), "roles", c.roles(),
                "corpCd", String.valueOf(c.corpCd()), "staff", c.isStaff());
    }

    @GetMapping("/finance")
    @PreAuthorize("hasAnyRole('finance_approver','support_supervisor')")
    Map<String, String> finance() {
        return Map.of("ok", "finance");
    }

    @GetMapping("/missing")
    Map<String, String> missing() {
        throw ApiException.notFound("Booking ZZZZZZ not found");
    }
}
