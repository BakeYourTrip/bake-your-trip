package com.bakeyourtrip.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class CommonUtilitiesTest {

    @Test
    void moneyConvertsBetweenPaiseAndRupeeStrings() {
        assertEquals("12345.50", Money.toRupees(1234550L));
        assertEquals("0.05", Money.toRupees(5L));
        assertEquals("350.00", Money.toRupees(35000L));
        assertEquals(1234550L, Money.toPaise("12345.50"));
        assertEquals(35000L, Money.toPaise("350"));
        assertEquals(35000L, Money.toPaise("350.0"));
        assertNull(Money.toRupees((Long) null));
        assertThrows(IllegalArgumentException.class, () -> Money.toPaise("1.234"));
        assertThrows(IllegalArgumentException.class, () -> Money.toPaise(" "));
    }

    @Test
    void timesAreWrittenWithTheIndiaOffset() {
        assertEquals("2026-12-04T07:10:00+05:30", Times.iso(LocalDateTime.of(2026, 12, 4, 7, 10)));
        assertEquals("2026-11-02T10:14:05+05:30", Times.iso(LocalDateTime.of(2026, 11, 2, 10, 14, 5)));
        assertNull(Times.iso((LocalDateTime) null));
        assertEquals("2026-12-04", Times.iso(LocalDate.of(2026, 12, 4)));
    }

    @Test
    void timesAreReadBackAsIndiaLocalTime() {
        assertEquals(LocalDateTime.of(2026, 12, 4, 7, 10), Times.parse("2026-12-04T07:10:00+05:30"));
        assertEquals(LocalDateTime.of(2026, 12, 4, 7, 10), Times.parse("2026-12-04T01:40:00Z"));
        assertEquals(LocalDateTime.of(2026, 12, 4, 7, 10), Times.parse("2026-12-04T07:10:00"));
    }

    @Test
    void pagingDefaultsAndLimits() {
        Paging p = Paging.of(null, null);
        assertEquals(0, p.page());
        assertEquals(20, p.size());
        assertEquals(40, Paging.of(2, 20).offset());
        assertEquals(100, Paging.of(0, 100).size());
        assertEquals("invalid_paging", assertThrows(ApiException.class, () -> Paging.of(0, 101)).code());
        assertThrows(ApiException.class, () -> Paging.of(-1, 20));
        assertThrows(ApiException.class, () -> Paging.of(0, 0));
    }

    @Test
    void clockCanBeFixedToADate() {
        BusinessClock fixed = BusinessClock.fixed("2026-12-01");
        assertEquals(LocalDate.of(2026, 12, 1), fixed.today());
        assertEquals(LocalDate.of(2026, 12, 1), fixed.now().toLocalDate());
        assertEquals(LocalDate.now(BusinessClock.ZONE), BusinessClock.system().today());
    }

    @Test
    void statusCodesHaveReadableText() {
        assertEquals("Confirmed", StatusText.booking("HK"));
        assertEquals("Refunded", StatusText.booking("RF"));
        assertEquals("Pending approval", StatusText.refund("P"));
        assertEquals("On time", StatusText.flight("ONT"));
        assertEquals("??", StatusText.booking("??"));
        assertNull(StatusText.booking(null));
    }
}
