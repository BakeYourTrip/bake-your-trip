package com.bakeyourtrip.refund;

/** A booking header with the tier of its corporate account (null for consumer bookings). */
public record BkgVo(long bkgId, String pnr, String corpCd, String tierCd, String statCd, long totAmt, long cnvFee) {

    public boolean platinum() {
        return "P".equals(tierCd);
    }
}
