package com.bakeyourtrip.booking;

import java.time.LocalDate;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.common.Page;
import com.bakeyourtrip.common.Paging;
import com.bakeyourtrip.security.Caller;
import com.bakeyourtrip.security.Scope;

@Service
public class BookingService {

    private static final Set<String> STATUSES = Set.of("HK", "TK", "XX", "UN", "RF");

    private final BookingRepository repository;

    BookingService(BookingRepository repository) {
        this.repository = repository;
    }

    public Page<BookingView> search(Caller caller, String corpCd, Long paxId, String status, LocalDate fromDate,
            LocalDate toDate, Integer page, Integer size) {
        Paging paging = Paging.of(page, size);
        String corp = blankToNull(corpCd);
        if (corp != null) {
            corp = corp.toUpperCase();
            // a company admin asking for another company's bookings gets the same answer as for a booking that does not exist
            if (caller.isTravelAdmin() && !caller.isStaff() && !corp.equals(caller.corpCd())) {
                throw ApiException.notFound("No bookings for company " + corp);
            }
        }
        String code = blankToNull(status);
        if (code != null) {
            code = code.toUpperCase();
            if (!STATUSES.contains(code)) {
                throw ApiException.badRequest("invalid_status", "status must be one of HK, TK, XX, UN, RF");
            }
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw ApiException.badRequest("invalid_dates", "fromDate must not be after toDate");
        }
        return repository.search(Scope.bookings(caller, "h"), new BookingFilter(corp, paxId, code, fromDate, toDate), paging);
    }

    public BookingView get(Caller caller, String pnr) {
        BookingView view = repository.findByPnr(Scope.bookings(caller, "h"), pnr.trim().toUpperCase());
        if (view == null) {
            throw ApiException.notFound("Booking " + pnr + " not found");
        }
        return view;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
