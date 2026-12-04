package com.bakeyourtrip.trip;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.security.Caller;

@RestController
@RequestMapping("/api/v2/trips")
class TripController {

    private final TripService service;

    TripController(TripService service) {
        this.service = service;
    }

    @GetMapping("/{pnr}")
    TripView get(@PathVariable String pnr) {
        return service.get(Caller.current(), pnr);
    }
}
