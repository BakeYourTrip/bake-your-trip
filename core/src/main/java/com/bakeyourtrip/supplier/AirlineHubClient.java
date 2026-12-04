package com.bakeyourtrip.supplier;

import java.time.LocalDate;

/**
 * Calls to the airline hub (Interface Contracts section 7). Implementations use a 15-second timeout and throw
 * {@link HubUnavailableException} on timeouts, connection failures and HTTP 503, and {@link HubRejectedException}
 * on other 4xx answers.
 */
public interface AirlineHubClient {

    /** {@code GET /hub/v1/flights/{carrier}/{flightNo}/{date}} */
    FlightStatus flightStatus(String carrier, String flightNo, LocalDate date);

    /** {@code POST /hub/v1/cancellations}: {@code segment} is the segment id as text. */
    HubResult cancel(String carrier, String ticketNo, String segment);

    /** {@code POST /hub/v1/refunds} */
    HubResult refund(String carrier, String ticketNo, long amountPaise);

    /** {@code POST /hub/v1/reissues} */
    HubResult reissue(String carrier, String ticketNo, String newFlightNo, LocalDate newDate);
}
