package com.bakeyourtrip.reissue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Times;
import com.bakeyourtrip.farerule.FareRuleDao;
import com.bakeyourtrip.farerule.PenaltyCalc;
import com.bakeyourtrip.farerule.RuleVo;
import com.bakeyourtrip.refund.BkgDao;
import com.bakeyourtrip.refund.BkgVo;
import com.bakeyourtrip.refund.SegVo;
import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubResult;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;
import com.bakeyourtrip.ws.Soap;
import com.bakeyourtrip.ws.gen.QuoteReissueRq;
import com.bakeyourtrip.ws.gen.QuoteReissueRs;
import com.bakeyourtrip.ws.gen.ReissueTicketRq;
import com.bakeyourtrip.ws.gen.ReissueTicketRs;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReissueService {

    private static final Set<String> LIVE = Set.of("HK", "TK");

    private final BkgDao bkgDao;
    private final FareRuleDao ruleDao;
    private final AirlineHubClient hub;
    private final EventPublisher events;
    private final BusinessClock clock;

    public ReissueService(BkgDao bkgDao, FareRuleDao ruleDao, AirlineHubClient hub, EventPublisher events, BusinessClock clock) {
        this.bkgDao = bkgDao;
        this.ruleDao = ruleDao;
        this.hub = hub;
        this.events = events;
        this.clock = clock;
    }

    /** A segment that may be changed, with the change fee for it. */
    private record Change(BkgVo booking, SegVo seg, long fee) {
    }

    /** Either a change that may go ahead or the error to answer with. */
    private record Check(Change change, String errCd, String errTxt) {
    }

    @Transactional(readOnly = true)
    public QuoteReissueRs quote(QuoteReissueRq rq) {
        Check check = check(Soap.pnr(rq.getPnr()), rq.getSegId(), Soap.localDate(rq.getNewDepDate()));
        QuoteReissueRs rs = new QuoteReissueRs();
        if (check.change() == null) {
            rs.setResultCd(Soap.ERR);
            rs.setErrCd(check.errCd());
            rs.setErrTxt(check.errTxt());
            return rs;
        }
        rs.setResultCd(Soap.OK);
        rs.setSegId(check.change().seg().segId());
        rs.setNewDepDate(rq.getNewDepDate());
        rs.setChngFee(Soap.reissuePaise(check.change().fee()));
        return rs;
    }

    @Transactional
    public ReissueTicketRs reissue(ReissueTicketRq rq) {
        LocalDate newDate = Soap.localDate(rq.getNewDepDate());
        Check check = check(Soap.pnr(rq.getPnr()), rq.getSegId(), newDate);
        ReissueTicketRs rs = new ReissueTicketRs();
        if (check.change() == null) {
            rs.setResultCd(Soap.ERR);
            rs.setErrCd(check.errCd());
            rs.setErrTxt(check.errTxt());
            return rs;
        }
        BkgVo booking = check.change().booking();
        SegVo seg = check.change().seg();
        String fltNo = rq.getFltNo().trim().toUpperCase();
        HubResult result;
        try {
            result = hub.reissue(seg.carrCd(), seg.tktNo(), fltNo, newDate);
        } catch (HubUnavailableException e) {
            rs.setResultCd(Soap.ERR);
            rs.setErrCd(Soap.AIRLINE_UNAVAILABLE);
            rs.setErrTxt(Soap.hubText(e));
            return rs;
        } catch (HubRejectedException e) {
            rs.setResultCd(Soap.ERR);
            rs.setErrCd(Soap.NO_AVAILABILITY);
            rs.setErrTxt("NO AVAILABILITY " + (e.getMessage() == null ? "" : e.getMessage()).trim());
            return rs;
        }
        String ticketNo = Optional.ofNullable(Soap.ticketNo(result == null ? null : result.reference())).orElse(seg.tktNo());
        LocalDateTime departure = newDate.atTime(seg.depDt().toLocalTime());
        LocalDateTime arrival = departure.plus(Duration.between(seg.depDt(), seg.arrDt()));
        bkgDao.reissueSegment(seg.segId(), fltNo, departure, arrival, ticketNo);
        bkgDao.touchHeader(booking.bkgId(), clock.now());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("segId", seg.segId());
        data.put("ticketNo", ticketNo);
        data.put("departure", Times.iso(departure));
        events.publish(EventTypes.TICKET_REISSUED, booking.pnr(), booking.corpCd(), data);

        rs.setResultCd(Soap.OK);
        rs.setSegId(seg.segId());
        rs.setTktNo(ticketNo);
        rs.setFltNo(fltNo);
        rs.setDepDt(Soap.dateTime(departure));
        rs.setChngFee(Soap.reissuePaise(check.change().fee()));
        return rs;
    }

    private Check check(String pnr, long segId, LocalDate newDate) {
        LocalDateTime now = clock.now();
        Optional<BkgVo> booking = bkgDao.findByPnr(pnr);
        if (booking.isEmpty()) {
            return new Check(null, Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        Optional<SegVo> found = bkgDao.segments(booking.get().bkgId()).stream().filter(s -> s.segId() == segId).findFirst();
        if (found.isEmpty()) {
            return new Check(null, Soap.PNR_NOT_FOUND, "SEG " + segId + " NOT FOUND");
        }
        SegVo seg = found.get();
        if (!LIVE.contains(seg.statCd()) || !seg.depDt().isAfter(now) || seg.tktNo() == null) {
            return new Check(null, Soap.NO_AVAILABILITY, "SEG " + segId + " NOT CHANGEABLE");
        }
        if (newDate.isBefore(clock.today())) {
            return new Check(null, Soap.NO_AVAILABILITY, "NO AVAILABILITY ON " + newDate);
        }
        Optional<RuleVo> rule = ruleDao.penaltyRule(seg.carrCd(), seg.fareBasis(), clock.today());
        if (rule.isEmpty()) {
            return new Check(null, Soap.NO_FARE_RULE, "NO FARE RULE");
        }
        long fee = PenaltyCalc.penalty(seg.baseFare(), rule.get(), booking.get().platinum(), seg.depDt(), now);
        return new Check(new Change(booking.get(), seg, fee), null, null);
    }
}
