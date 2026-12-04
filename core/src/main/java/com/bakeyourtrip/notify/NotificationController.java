package com.bakeyourtrip.notify;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.Page;

@RestController
@RequestMapping("/api/v2/notifications")
@PreAuthorize("hasAnyRole('integration','support_agent','support_supervisor','finance_approver')")
class NotificationController {

    private final NotificationService service;

    NotificationController(NotificationService service) {
        this.service = service;
    }

    /** Request body of {@code POST /notifications}. */
    record NotificationRequest(String channel, String to, String template, Map<String, Object> params) {
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotificationView create(@RequestBody NotificationRequest request) {
        return service.queue(request);
    }

    @GetMapping("/outbox")
    Page<NotificationView> outbox(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return service.outbox(channel, page, size);
    }
}
