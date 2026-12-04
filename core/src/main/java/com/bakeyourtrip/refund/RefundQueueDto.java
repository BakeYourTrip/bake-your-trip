package com.bakeyourtrip.refund;

import java.util.List;

/** A refund request as shown in the approval queue. */
public record RefundQueueDto(
        String rfndRef,
        String pnr,
        String corpCd,
        List<Long> segIds,
        String requestedAmount,
        String penaltyAmount,
        String status,
        String statusText,
        String reason,
        String requestedBy,
        String requestedAt) {
}
