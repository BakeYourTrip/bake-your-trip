package com.bakeyourtrip.askbyt;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bakeyourtrip.admin.ParamRepository;
import com.bakeyourtrip.askbyt.AskBytController.AskRequest;
import com.bakeyourtrip.askbyt.AskBytController.AskResponse;
import com.bakeyourtrip.askbyt.DeskClient.DeskException;
import com.bakeyourtrip.askbyt.FaqRepository.Faq;

import jakarta.annotation.PreDestroy;

@Service
class AskBytService {

    static final String NO_ANSWER = "Sorry, I can't help with that. Please contact BYT care.";
    private static final int MIN_HITS = 2;
    private static final long DEFAULT_TIMEOUT_MS = 8000;

    private static final Logger LOG = LoggerFactory.getLogger(AskBytService.class);

    private final FaqRepository faq;
    private final ParamRepository params;
    private final DeskClient desk;
    private final ExecutorService shadow = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "askbyt-shadow");
        t.setDaemon(true);
        return t;
    });

    AskBytService(FaqRepository faq, ParamRepository params, DeskClient desk) {
        this.faq = faq;
        this.params = params;
        this.desk = desk;
    }

    AskResponse ask(AskRequest request, String authorization) {
        Map<String, String> settings = params.values("ASK_BYT_MODE", "ASK_BYT_DESK_URL", "ASK_BYT_DESK_TIMEOUT_MS");
        String mode = settings.getOrDefault("ASK_BYT_MODE", "legacy");
        String url = settings.getOrDefault("ASK_BYT_DESK_URL", "");
        long timeout = timeout(settings.get("ASK_BYT_DESK_TIMEOUT_MS"));

        AskResponse legacy = legacy(request.question());
        switch (mode) {
            case "shadow" -> {
                shadow(request, authorization, url, timeout, legacy);
                return legacy;
            }
            case "desk" -> {
                return fromDesk(request, authorization, url, timeout, legacy);
            }
            default -> {
                return legacy;
            }
        }
    }

    AskResponse legacy(String question) {
        String text = question.toLowerCase();
        Faq best = null;
        int bestHits = 0;
        for (Faq entry : faq.active()) {
            int hits = 0;
            for (String keyword : entry.keywords()) {
                if (text.contains(keyword)) {
                    hits++;
                }
            }
            if (hits > bestHits) {
                best = entry;
                bestHits = hits;
            }
        }
        if (best == null || bestHits < MIN_HITS) {
            return new AskResponse(NO_ANSWER, "legacy", null);
        }
        return new AskResponse(best.answer(), "legacy", best.id());
    }

    private AskResponse fromDesk(AskRequest request, String authorization, String url, long timeout, AskResponse legacy) {
        if (url.isBlank()) {
            LOG.warn("askbyt desk unavailable", kv("reason", "no desk url configured"));
            return fallback(legacy);
        }
        long started = System.nanoTime();
        try {
            String answer = desk.ask(url, authorization, request.question(), request.sessionId(), request.pnr(), timeout);
            LOG.info("askbyt desk answered", kv("mode", "desk"), kv("session_id", request.sessionId()),
                    kv("duration_ms", millis(started)));
            return new AskResponse(answer, "desk", null);
        } catch (DeskException e) {
            LOG.warn("askbyt desk failed, answering from the legacy bot", kv("reason", e.getMessage()),
                    kv("duration_ms", millis(started)));
            return fallback(legacy);
        }
    }

    private void shadow(AskRequest request, String authorization, String url, long timeout, AskResponse legacy) {
        if (url.isBlank()) {
            LOG.info("askbyt shadow skipped", kv("reason", "no desk url configured"));
            return;
        }
        shadow.submit(() -> {
            long started = System.nanoTime();
            String deskAnswer = null;
            String error = null;
            try {
                deskAnswer = desk.ask(url, authorization, request.question(), request.sessionId(), request.pnr(), timeout);
            } catch (DeskException e) {
                error = e.getMessage();
            }
            LOG.info("askbyt shadow", kv("mode", "shadow"), kv("session_id", request.sessionId()),
                    kv("legacy_answer", legacy.answer()), kv("desk_answer", deskAnswer), kv("desk_error", error),
                    kv("duration_ms", millis(started)));
        });
    }

    private static AskResponse fallback(AskResponse legacy) {
        return new AskResponse(legacy.answer(), "fallback", legacy.matchedId());
    }

    private static long timeout(String value) {
        try {
            long parsed = Long.parseLong(value == null ? "" : value.trim());
            return parsed > 0 ? parsed : DEFAULT_TIMEOUT_MS;
        } catch (NumberFormatException e) {
            return DEFAULT_TIMEOUT_MS;
        }
    }

    private static long millis(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000;
    }

    @PreDestroy
    void stop() {
        shadow.shutdownNow();
    }
}
