package com.bakeyourtrip.supplier;

/** Hub acknowledgement of a cancellation, refund or reissue: its reference (may be null) and any detail text. */
public record HubResult(String reference, String detail) {
}
