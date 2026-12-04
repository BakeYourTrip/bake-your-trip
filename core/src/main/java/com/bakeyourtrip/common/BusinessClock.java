package com.bakeyourtrip.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Source of "today" and "now" in India local time. When {@code BYT_CLOCK_DATE} is set, the date is fixed
 * and only the time of day moves.
 */
@Component
public class BusinessClock {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final LocalDate fixedDate;

    public BusinessClock(@Value("${byt.clock-date:}") String clockDate) {
        this.fixedDate = clockDate == null || clockDate.isBlank() ? null : LocalDate.parse(clockDate.trim());
    }

    public static BusinessClock system() {
        return new BusinessClock("");
    }

    public static BusinessClock fixed(String isoDate) {
        return new BusinessClock(isoDate);
    }

    public LocalDate today() {
        return fixedDate != null ? fixedDate : LocalDate.now(ZONE);
    }

    public LocalDateTime now() {
        LocalDateTime real = LocalDateTime.now(ZONE);
        return fixedDate != null ? LocalDateTime.of(fixedDate, LocalTime.from(real)) : real;
    }
}
