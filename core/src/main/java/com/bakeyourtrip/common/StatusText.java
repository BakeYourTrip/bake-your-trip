package com.bakeyourtrip.common;

import java.util.Map;

/** Readable text for the code sets of the schema. */
public final class StatusText {

    private static final Map<String, String> BOOKING = Map.of(
            "HK", "Confirmed",
            "TK", "Schedule change accepted",
            "XX", "Cancelled",
            "UN", "Unable (airline cancelled)",
            "RF", "Refunded");
    private static final Map<String, String> REFUND = Map.of(
            "P", "Pending approval",
            "A", "Approved",
            "R", "Rejected",
            "D", "Disbursed",
            "X", "Withdrawn");
    private static final Map<String, String> FLIGHT = Map.of(
            "ONT", "On time",
            "DLY", "Delayed",
            "CNX", "Cancelled",
            "DIV", "Diverted");

    private StatusText() {
    }

    public static String booking(String code) {
        return lookup(BOOKING, code);
    }

    public static String refund(String code) {
        return lookup(REFUND, code);
    }

    public static String flight(String code) {
        return lookup(FLIGHT, code);
    }

    private static String lookup(Map<String, String> map, String code) {
        if (code == null) {
            return null;
        }
        String c = code.trim();
        return map.getOrDefault(c, c);
    }
}
