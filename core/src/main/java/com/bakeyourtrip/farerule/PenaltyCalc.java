package com.bakeyourtrip.farerule;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Penalty for one segment: a percentage of the base fare rounded down to whole rupees, capped per segment. Platinum
 * corporate accounts pay nothing when the request is made at least 72 hours before departure.
 */
public final class PenaltyCalc {

    private static final BigDecimal PAISE_PER_RUPEE_PERCENT = BigDecimal.valueOf(10_000);
    private static final long PAISE_PER_RUPEE = 100;
    private static final long WAIVER_HOURS = 72;

    private PenaltyCalc() {
    }

    public static long penalty(long baseFarePaise, RuleVo rule, boolean platinum, LocalDateTime departure, LocalDateTime now) {
        if (platinum && !departure.isBefore(now.plusHours(WAIVER_HOURS))) {
            return 0;
        }
        long rupees = BigDecimal.valueOf(baseFarePaise).multiply(rule.cnxPct())
                .divide(PAISE_PER_RUPEE_PERCENT, 0, RoundingMode.FLOOR).longValue();
        return Math.min(rupees * PAISE_PER_RUPEE, rule.cnxCap());
    }
}
