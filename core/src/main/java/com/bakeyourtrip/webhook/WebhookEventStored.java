package com.bakeyourtrip.webhook;

/** Published after the transaction that stored the event has committed; the dispatcher listens for it. */
public record WebhookEventStored(String evtId) {
}
