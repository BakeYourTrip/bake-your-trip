package com.bakeyourtrip.booking;

import java.util.List;

/** A booking as returned by {@code /api/v2/bookings}: rupee strings, India time with offset. */
public record BookingView(
        String pnr,
        String corpCd,
        long paxId,
        String status,
        String statusText,
        String channel,
        String totalAmount,
        String convenienceFee,
        String createdAt,
        List<SegmentView> segments) {

    public record SegmentView(
            long segId,
            int segNo,
            String carrier,
            String flightNo,
            String from,
            String to,
            String departure,
            String arrival,
            String fareBasis,
            String cabin,
            String baseFare,
            String tax,
            String status,
            String ticketNo) {
    }
}
