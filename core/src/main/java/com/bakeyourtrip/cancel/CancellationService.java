package com.bakeyourtrip.cancel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.refund.BkgDao;
import com.bakeyourtrip.refund.BkgVo;
import com.bakeyourtrip.refund.SegVo;
import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;
import com.bakeyourtrip.ws.Soap;
import com.bakeyourtrip.ws.gen.CancelBookingRq;
import com.bakeyourtrip.ws.gen.CancelBookingRs;
import com.bakeyourtrip.ws.gen.CancelSegmentRq;
import com.bakeyourtrip.ws.gen.CancelSegmentRs;
import com.bakeyourtrip.ws.gen.CxSegStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancellationService {

    private static final Set<String> LIVE = Set.of("HK", "TK");
    private static final Set<String> CLOSED = Set.of("XX", "UN", "RF");

    private final BkgDao bkgDao;
    private final AirlineHubClient hub;
    private final EventPublisher events;
    private final BusinessClock clock;

    public CancellationService(BkgDao bkgDao, AirlineHubClient hub, EventPublisher events, BusinessClock clock) {
        this.bkgDao = bkgDao;
        this.hub = hub;
        this.events = events;
        this.clock = clock;
    }

    /** The result of asking the hub to cancel a list of segments, in order, stopping at the first failure. */
    private record Outcome(List<SegVo> cancelled, String failCode, String failText) {
    }

    @Transactional
    public CancelBookingRs cancelBooking(CancelBookingRq rq) {
        LocalDateTime now = clock.now();
        Optional<BkgVo> found = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (found.isEmpty()) {
            return bookingError(Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        BkgVo booking = found.get();
        List<SegVo> all = bkgDao.segments(booking.bkgId());
        List<SegVo> targets = all.stream().filter(s -> LIVE.contains(s.statCd()) && s.depDt().isAfter(now)).toList();
        if (targets.isEmpty()) {
            return bookingError(Soap.ALREADY_CANCELLED, "BOOKING ALREADY CANCELLED");
        }
        Outcome outcome = cancel(targets);
        if (outcome.cancelled().isEmpty()) {
            return bookingError(outcome.failCode(), outcome.failText());
        }
        List<SegVo> after = bkgDao.segments(booking.bkgId());
        String status = settle(booking, after, now);
        CancelBookingRs rs = new CancelBookingRs();
        rs.setPnr(booking.pnr());
        rs.setBkgStat(status);
        after.forEach(s -> rs.getSeg().add(segStatus(s)));
        if (outcome.failCode() == null) {
            rs.setResultCd(Soap.OK);
        } else {
            rs.setResultCd(Soap.WARN);
            rs.setErrCd(outcome.failCode());
            rs.setErrTxt(outcome.failText());
        }
        return rs;
    }

    @Transactional
    public CancelSegmentRs cancelSegment(CancelSegmentRq rq) {
        LocalDateTime now = clock.now();
        Optional<BkgVo> found = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (found.isEmpty()) {
            return segmentError(Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        BkgVo booking = found.get();
        List<SegVo> all = bkgDao.segments(booking.bkgId());
        Optional<SegVo> target = all.stream().filter(s -> s.segId() == rq.getSegId()).findFirst();
        if (target.isEmpty()) {
            return segmentError(Soap.PNR_NOT_FOUND, "SEG " + rq.getSegId() + " NOT FOUND");
        }
        SegVo seg = target.get();
        if (!LIVE.contains(seg.statCd()) || !seg.depDt().isAfter(now)) {
            return segmentError(Soap.ALREADY_CANCELLED, "SEG " + seg.segId() + " ALREADY CANCELLED");
        }
        Outcome outcome = cancel(List.of(seg));
        if (outcome.cancelled().isEmpty()) {
            return segmentError(outcome.failCode(), outcome.failText());
        }
        List<SegVo> after = bkgDao.segments(booking.bkgId());
        String status = settle(booking, after, now);
        CancelSegmentRs rs = new CancelSegmentRs();
        rs.setResultCd(Soap.OK);
        rs.setPnr(booking.pnr());
        rs.setBkgStat(status);
        after.forEach(s -> rs.getSeg().add(segStatus(s)));
        return rs;
    }

    private Outcome cancel(List<SegVo> targets) {
        List<SegVo> cancelled = new ArrayList<>();
        for (SegVo seg : targets) {
            try {
                if (seg.tktNo() != null) {
                    hub.cancel(seg.carrCd(), seg.tktNo(), String.valueOf(seg.segId()));
                }
            } catch (HubUnavailableException | HubRejectedException e) {
                return new Outcome(cancelled, Soap.hubCode(e), Soap.hubText(e));
            }
            bkgDao.updateSegmentStatus(seg.segId(), "XX");
            cancelled.add(seg);
        }
        return new Outcome(cancelled, null, null);
    }

    /** Closes the booking header when no segment is left to fly, then announces the change. Returns the header status. */
    private String settle(BkgVo booking, List<SegVo> segments, LocalDateTime now) {
        String status = booking.statCd();
        if (segments.stream().allMatch(s -> CLOSED.contains(s.statCd()))) {
            status = "XX";
            bkgDao.updateHeaderStatus(booking.bkgId(), status, now);
        } else {
            bkgDao.touchHeader(booking.bkgId(), now);
        }
        List<Map<String, Object>> segs = new ArrayList<>();
        for (SegVo s : segments) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("segId", s.segId());
            entry.put("status", s.statCd());
            segs.add(entry);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", status);
        data.put("segments", segs);
        events.publish(EventTypes.BOOKING_UPDATED, booking.pnr(), booking.corpCd(), data);
        return status;
    }

    private static CxSegStatus segStatus(SegVo seg) {
        CxSegStatus out = new CxSegStatus();
        out.setSegId(seg.segId());
        out.setSegStat(seg.statCd());
        return out;
    }

    private static CancelBookingRs bookingError(String code, String text) {
        CancelBookingRs rs = new CancelBookingRs();
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }

    private static CancelSegmentRs segmentError(String code, String text) {
        CancelSegmentRs rs = new CancelSegmentRs();
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }
}
