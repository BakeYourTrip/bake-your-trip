package com.bakeyourtrip.notify;

import java.util.Map;

/** One row of the notification outbox; {@code status} {@code Q} means queued for the mail and SMS gateway. */
public record NotificationView(long id, String channel, String to, String template, Map<String, Object> params,
        String status, String createdAt) {
}
