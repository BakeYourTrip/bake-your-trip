package com.bakeyourtrip.refund;

import java.time.LocalDateTime;

/** A refund request as stored, with the PNR of its booking. */
public record RfndVo(String rfndRef, long bkgId, String pnr, String segIds, long reqAmt, long pnltyAmt, String sts, String rsnCd,
        String clntRef, String reqBy, String apprBy, LocalDateTime reqDt, LocalDateTime updDt) {
}
