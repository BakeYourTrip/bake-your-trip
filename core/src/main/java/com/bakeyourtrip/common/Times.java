package com.bakeyourtrip.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Database timestamps hold India local time without a zone. On the wire they are ISO-8601 with +05:30.
 */
public final class Times {

    public static final ZoneOffset IST = ZoneOffset.ofHoursMinutes(5, 30);
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private Times() {
    }

    public static String iso(LocalDateTime local) {
        return local == null ? null : ISO.format(local.atOffset(IST));
    }

    public static String iso(LocalDate date) {
        return date == null ? null : date.toString();
    }

    /** Parses an ISO date-time with any offset into India local time; text without an offset is taken as India time. */
    public static LocalDateTime parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String t = text.trim();
        try {
            return OffsetDateTime.parse(t, ISO).withOffsetSameInstant(IST).toLocalDateTime();
        } catch (DateTimeParseException e) {
            return LocalDateTime.parse(t);
        }
    }
}
