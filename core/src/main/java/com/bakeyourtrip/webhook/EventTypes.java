package com.bakeyourtrip.webhook;

import java.util.Set;

/** The webhook event types. */
public final class EventTypes {

    public static final String BOOKING_UPDATED = "booking.updated";
    public static final String FLIGHT_DISRUPTED = "flight.disrupted";
    public static final String REFUND_STATUS_CHANGED = "refund.status_changed";
    public static final String TICKET_REISSUED = "ticket.reissued";

    public static final Set<String> ALL = Set.of(BOOKING_UPDATED, FLIGHT_DISRUPTED, REFUND_STATUS_CHANGED, TICKET_REISSUED);

    private EventTypes() {
    }
}
