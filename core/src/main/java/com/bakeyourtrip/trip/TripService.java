package com.bakeyourtrip.trip;

import org.springframework.stereotype.Service;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.security.Caller;
import com.bakeyourtrip.security.Scope;

@Service
public class TripService {

    private final TripRepository repository;

    TripService(TripRepository repository) {
        this.repository = repository;
    }

    public TripView get(Caller caller, String pnr) {
        TripView trip = repository.find(Scope.bookings(caller, "h"), pnr.trim().toUpperCase());
        if (trip == null) {
            throw ApiException.notFound("Booking " + pnr + " not found");
        }
        return trip;
    }
}
