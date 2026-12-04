package com.bakeyourtrip.traveller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.security.Caller;

@RestController
@RequestMapping("/api/v2/travellers")
class TravellerController {

    private final TravellerService service;

    TravellerController(TravellerService service) {
        this.service = service;
    }

    @GetMapping("/{paxId}")
    TravellerView get(@PathVariable long paxId) {
        return service.get(Caller.current(), paxId);
    }

    @GetMapping
    TravellerView byEmail(@RequestParam(required = false) String email) {
        return service.byEmail(Caller.current(), email);
    }
}
