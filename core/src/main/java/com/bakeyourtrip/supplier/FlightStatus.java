package com.bakeyourtrip.supplier;

/** Flight status as reported by the hub: {@code ONT}, {@code DLY}, {@code CNX} or {@code DIV}. */
public record FlightStatus(String statusCd, int delayMin) {
}
