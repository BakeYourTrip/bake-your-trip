package com.bakeyourtrip.refund;

import java.time.LocalDateTime;

/** A booking segment as stored: amounts in paise, times in India local time. */
public record SegVo(long segId, long bkgId, int segNo, String carrCd, String fltNo, LocalDateTime depDt, LocalDateTime arrDt,
        String fareBasis, String cabinCd, long baseFare, long taxAmt, String statCd, String tktNo) {
}
