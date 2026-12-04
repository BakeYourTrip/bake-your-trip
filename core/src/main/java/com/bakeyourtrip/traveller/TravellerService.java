package com.bakeyourtrip.traveller;

import org.springframework.stereotype.Service;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.security.Caller;

@Service
public class TravellerService {

    private final TravellerRepository repository;
    private final BusinessClock clock;

    TravellerService(TravellerRepository repository, BusinessClock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public TravellerView get(Caller caller, long paxId) {
        TravellerView view = repository.findById(caller, paxId, clock.today());
        if (view == null) {
            throw ApiException.notFound("Traveller " + paxId + " not found");
        }
        return view;
    }

    public TravellerView byEmail(Caller caller, String email) {
        if (email == null || email.isBlank()) {
            throw ApiException.badRequest("missing_parameter", "email is required");
        }
        TravellerView view = repository.findByEmail(caller, email.trim(), clock.today());
        if (view == null) {
            throw ApiException.notFound("No traveller with that e-mail");
        }
        return view;
    }
}
