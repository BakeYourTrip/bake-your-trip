package com.bakeyourtrip.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Amounts are stored as integer paise and exposed as rupee strings with two decimals. */
public final class Money {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Money() {
    }

    public static String toRupees(long paise) {
        return BigDecimal.valueOf(paise).divide(HUNDRED, 2, RoundingMode.UNNECESSARY).toPlainString();
    }

    public static String toRupees(Long paise) {
        return paise == null ? null : toRupees(paise.longValue());
    }

    /** Parses a rupee amount such as "12345.50"; more than two decimals is rejected. */
    public static long toPaise(String rupees) {
        if (rupees == null || rupees.isBlank()) {
            throw new IllegalArgumentException("amount is required");
        }
        BigDecimal value = new BigDecimal(rupees.trim());
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("amount has more than two decimals: " + rupees);
        }
        return value.multiply(HUNDRED).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
    }
}
