package com.bakeyourtrip.webhook;

import java.util.Map;

/**
 * Records a business event for delivery to webhook subscribers.
 *
 * <p>The event is stored in {@code WEBHOOK_EVT} within the caller's transaction; once that transaction commits a
 * {@link WebhookEventStored} application event tells the dispatcher to deliver it.
 */
public interface EventPublisher {

    /**
     * @param type  one of {@link EventTypes}
     * @param pnr   booking reference, may be null
     * @param corpCd company code, null for consumer bookings
     * @param data  the type-specific {@code data} object of the payload
     * @return the event id ({@code evt_} followed by 12 characters)
     */
    String publish(String type, String pnr, String corpCd, Map<String, Object> data);
}
