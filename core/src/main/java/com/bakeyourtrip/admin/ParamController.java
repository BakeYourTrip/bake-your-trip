package com.bakeyourtrip.admin;

import java.net.URI;
import java.util.List;
import java.util.Set;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.admin.ParamRepository.Param;
import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.security.Caller;

@RestController
@RequestMapping("/api/v2/admin/params")
@PreAuthorize("hasRole('support_supervisor')")
class ParamController {

    private static final Set<String> ASK_MODES = Set.of("legacy", "shadow", "desk");

    private final ParamRepository params;
    private final BusinessClock clock;

    ParamController(ParamRepository params, BusinessClock clock) {
        this.params = params;
        this.clock = clock;
    }

    record ParamUpdate(String value) {
    }

    @GetMapping
    List<Param> list() {
        return params.all();
    }

    @PutMapping("/{name}")
    Param update(@PathVariable String name, @RequestBody ParamUpdate body) {
        if (params.find(name) == null) {
            throw ApiException.notFound("Parameter " + name + " not found");
        }
        String value = body == null || body.value() == null ? "" : body.value().trim();
        validate(name, value);
        String by = Caller.current().principalName();
        params.update(name, value, by == null || by.length() <= 40 ? by : by.substring(0, 40), clock.now());
        return params.find(name);
    }

    private static void validate(String name, String value) {
        switch (name) {
            case "ASK_BYT_MODE" -> {
                if (!ASK_MODES.contains(value)) {
                    throw ApiException.badRequest("invalid_value", "ASK_BYT_MODE must be legacy, shadow or desk");
                }
            }
            case "ASK_BYT_DESK_TIMEOUT_MS" -> {
                if (!value.matches("\\d{1,6}") || Integer.parseInt(value) < 1) {
                    throw ApiException.badRequest("invalid_value", "ASK_BYT_DESK_TIMEOUT_MS must be a positive number of milliseconds");
                }
            }
            case "ASK_BYT_DESK_URL" -> {
                if (!value.isEmpty() && !isHttpUrl(value)) {
                    throw ApiException.badRequest("invalid_value", "ASK_BYT_DESK_URL must be empty or an http(s) URL");
                }
            }
            default -> {
            }
        }
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) && uri.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
