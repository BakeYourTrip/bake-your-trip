package com.bakeyourtrip.askbyt;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.security.Caller;

/** BYT's help bot, embedded in the web app as a chat widget. Any signed-in user may ask. */
@RestController
@RequestMapping("/api/v1/askbyt")
class AskBytController {

    private static final int MAX_QUESTION = 1000;

    private final AskBytService service;

    AskBytController(AskBytService service) {
        this.service = service;
    }

    record AskRequest(String question, String sessionId, String pnr) {
    }

    record AskResponse(String answer, String source, Integer matchedId) {
    }

    @PostMapping
    AskResponse ask(@RequestBody AskRequest request) {
        Caller.current();
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw ApiException.badRequest("invalid_question", "question is required");
        }
        if (request.question().length() > MAX_QUESTION) {
            throw ApiException.badRequest("invalid_question", "question is longer than " + MAX_QUESTION + " characters");
        }
        return service.ask(request, bearer());
    }

    /** The access token of the signed-in user, passed on to the Desk as that user. */
    private static String bearer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt jwt ? "Bearer " + jwt.getTokenValue() : null;
    }
}
