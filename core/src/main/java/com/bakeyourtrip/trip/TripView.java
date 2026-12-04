package com.bakeyourtrip.trip;

import java.util.List;

/** A booking's journey: every segment with its live flight status and the latest refund against it. */
public record TripView(String pnr, String corpCd, String status, String statusText, List<TripSegment> segments) {

    public record TripSegment(
            long segId,
            int segNo,
            String carrier,
            String flightNo,
            String from,
            String to,
            String departure,
            String arrival,
            String cabin,
            String status,
            FlightStatusView flightStatus,
            RefundView latestRefund) {
    }

    public record FlightStatusView(String statusCd, int delayMin, String updatedAt) {
    }

    public record RefundView(String rfndRef, String status, String amount, String requestedAt) {
    }
}
