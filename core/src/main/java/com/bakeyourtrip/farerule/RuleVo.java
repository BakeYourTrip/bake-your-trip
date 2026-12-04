package com.bakeyourtrip.farerule;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A row of {@code FARE_RL}: the penalty percentage and per-segment cap in paise, and the published text. */
public record RuleVo(String carrCd, String fareBasis, String rlCat, BigDecimal cnxPct, long cnxCap, String rlTxt,
        LocalDate effFrom, LocalDate effTo) {
}
