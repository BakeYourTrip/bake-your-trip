package com.bakeyourtrip.refund;

import java.util.Set;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.security.Caller;

/** The refund approval queue used by finance: list requests, approve or reject the pending ones. */
@RestController
@RequestMapping("/api/v2/refunds")
class RefundQueueController {

    private static final Set<String> STATUSES = Set.of("P", "A", "R", "D", "X");

    private final RefundQueueRepository repository;
    private final BusinessClock clock;

    RefundQueueController(RefundQueueRepository repository, BusinessClock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('integration','support_agent','support_supervisor','finance_approver')")
    Page<RefundQueueDto> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        Paging paging = Paging.of(page, size);
        String code = status == null || status.isBlank() ? null : status.trim().toUpperCase();
        if (code != null && !STATUSES.contains(code)) {
            throw ApiException.badRequest("invalid_status", "status must be one of P, A, R, D, X");
        }
        return repository.list(code, paging);
    }

    @PostMapping("/{rfndRef}/approve")
    @PreAuthorize("hasAnyRole('finance_approver','support_supervisor')")
    RefundQueueDto approve(@PathVariable String rfndRef) {
        return decide(rfndRef, "A");
    }

    @PostMapping("/{rfndRef}/reject")
    @PreAuthorize("hasAnyRole('finance_approver','support_supervisor')")
    RefundQueueDto reject(@PathVariable String rfndRef) {
        return decide(rfndRef, "R");
    }

    private RefundQueueDto decide(String rfndRef, String status) {
        String by = Caller.current().principalName();
        String approver = by == null || by.length() <= 40 ? by : by.substring(0, 40);
        return repository.decide(rfndRef.trim().toUpperCase(), status, approver, clock.now());
    }
}
