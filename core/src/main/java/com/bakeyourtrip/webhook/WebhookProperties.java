package com.bakeyourtrip.webhook;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Delivery settings; the defaults are the production values. */
@Component
@ConfigurationProperties(prefix = "byt.webhook")
public class WebhookProperties {

    private int workers = 4;
    private long timeoutMs = 2000;
    private List<Duration> retryDelays = List.of(Duration.ofSeconds(10), Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(30));
    private long duplicateDelayMs = 300;
    private long retryPollMs = 1000;

    public int getWorkers() {
        return workers;
    }

    public void setWorkers(int workers) {
        this.workers = workers;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public List<Duration> getRetryDelays() {
        return retryDelays;
    }

    public void setRetryDelays(List<Duration> retryDelays) {
        this.retryDelays = retryDelays;
    }

    public long getDuplicateDelayMs() {
        return duplicateDelayMs;
    }

    public void setDuplicateDelayMs(long duplicateDelayMs) {
        this.duplicateDelayMs = duplicateDelayMs;
    }

    public long getRetryPollMs() {
        return retryPollMs;
    }

    public void setRetryPollMs(long retryPollMs) {
        this.retryPollMs = retryPollMs;
    }
}
