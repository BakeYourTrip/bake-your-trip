package com.bakeyourtrip.booking;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.security.Caller;

@RestController
@RequestMapping("/api/v2/bookings")
class BookingController {

    private final BookingService service;

    BookingController(BookingService service) {
        this.service = service;
    }

    @GetMapping
    Page<BookingView> list(
            @RequestParam(required = false) String corpCd,
            @RequestParam(required = false) Long paxId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return service.search(Caller.current(), corpCd, paxId, status, fromDate, toDate, page, size);
    }

    @GetMapping("/{pnr}")
    BookingView get(@PathVariable String pnr) {
        return service.get(Caller.current(), pnr);
    }
}
