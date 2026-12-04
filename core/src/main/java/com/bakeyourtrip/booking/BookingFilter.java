package com.bakeyourtrip.booking;

import java.time.LocalDate;

/** Optional filters of the booking list. Dates apply to the creation date and are inclusive. */
public record BookingFilter(String corpCd, Long paxId, String status, LocalDate fromDate, LocalDate toDate) {
}
