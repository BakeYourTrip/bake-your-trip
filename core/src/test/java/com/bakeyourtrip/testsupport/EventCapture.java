package com.bakeyourtrip.testsupport;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.bakeyourtrip.webhook.WebhookEventStored;

/** Collects {@link WebhookEventStored} events published during a test. */
@Component
public class EventCapture {

    private final List<String> stored = new CopyOnWriteArrayList<>();

    @EventListener
    void on(WebhookEventStored event) {
        stored.add(event.evtId());
    }

    public List<String> stored() {
        return stored;
    }

    public void clear() {
        stored.clear();
    }
}
