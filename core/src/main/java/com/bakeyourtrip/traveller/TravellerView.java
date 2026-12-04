package com.bakeyourtrip.traveller;

/** A traveller as returned by {@code /api/v2/travellers}. {@code corpCd} is null for consumers. */
public record TravellerView(long paxId, String firstName, String lastName, String email, String mobile, String corpCd) {
}
