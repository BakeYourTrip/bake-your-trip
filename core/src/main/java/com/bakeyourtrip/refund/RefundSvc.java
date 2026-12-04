package com.bakeyourtrip.refund;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.common.Money;
import com.bakeyourtrip.farerule.FareRuleDao;
import com.bakeyourtrip.farerule.PenaltyCalc;
import com.bakeyourtrip.farerule.RuleVo;
import com.bakeyourtrip.supplier.AirlineHubClient;
import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.webhook.EventPublisher;
import com.bakeyourtrip.webhook.EventTypes;
import com.bakeyourtrip.ws.Soap;
import com.bakeyourtrip.ws.gen.GetRefundStatusRq;
import com.bakeyourtrip.ws.gen.GetRefundStatusRs;
import com.bakeyourtrip.ws.gen.QuoteRefundRq;
import com.bakeyourtrip.ws.gen.QuoteRefundRs;
import com.bakeyourtrip.ws.gen.RequestRefundRq;
import com.bakeyourtrip.ws.gen.RequestRefundRs;
import com.bakeyourtrip.ws.gen.RfSegLine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefundSvc {

    private static final String NOT_REFUNDABLE_TEXT = "NOT REFUNDABLE";
    private static final String NO_RULE_TEXT = "NO FARE RULE";

    private final BkgDao bkgDao;
    private final RefundDao refundDao;
    private final FareRuleDao ruleDao;
    private final AirlineHubClient hub;
    private final EventPublisher events;
    private final BusinessClock clock;
    private final long autoApprovePaise;

    public RefundSvc(BkgDao bkgDao, RefundDao refundDao, FareRuleDao ruleDao, AirlineHubClient hub, EventPublisher events,
            BusinessClock clock, @Value("${byt.refund.auto-approve-paise:1000000}") long autoApprovePaise) {
        this.bkgDao = bkgDao;
        this.refundDao = refundDao;
        this.ruleDao = ruleDao;
        this.hub = hub;
        this.events = events;
        this.clock = clock;
        this.autoApprovePaise = autoApprovePaise;
    }

    /** What a segment would refund: base fare less the penalty, plus taxes. The convenience fee is never refunded. */
    private record Line(SegVo seg, long penalty, long refund) {
    }

    private record Refusal(long segId, String code, String text) {
    }

    private record Evaluation(List<Line> lines, List<Refusal> refusals) {
    }

    @Transactional(readOnly = true)
    public QuoteRefundRs quote(QuoteRefundRq rq) {
        Optional<BkgVo> booking = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (booking.isEmpty()) {
            return quoteError(Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        Evaluation ev = evaluate(booking.get(), bkgDao.segments(booking.get().bkgId()), parseSegIds(rq.getSegIds()), clock.now());
        if (ev.lines().isEmpty()) {
            return quoteError(refusalCode(ev), refusalText(ev));
        }
        SegVo first = ev.lines().get(0).seg();
        try {
            hub.flightStatus(first.carrCd(), first.fltNo(), first.depDt().toLocalDate());
        } catch (HubUnavailableException e) {
            return quoteError(Soap.AIRLINE_UNAVAILABLE, Soap.hubText(e));
        } catch (HubRejectedException e) {
            // the hub does not know the flight any more; the stored fare data is still what the quote is based on
        }
        QuoteRefundRs rs = new QuoteRefundRs();
        long total = 0;
        long penalties = 0;
        for (Line line : ev.lines()) {
            RfSegLine out = new RfSegLine();
            out.setSegId(line.seg().segId());
            out.setBaseFare(Soap.refundPaise(line.seg().baseFare()));
            out.setPnltyAmt(Soap.refundPaise(line.penalty()));
            out.setTaxAmt(Soap.refundPaise(line.seg().taxAmt()));
            out.setRfndAmt(Soap.refundPaise(line.refund()));
            rs.getSeg().add(out);
            total += line.refund();
            penalties += line.penalty();
        }
        rs.setReqAmt(Soap.refundPaise(total));
        rs.setPnltyAmt(Soap.refundPaise(penalties));
        if (ev.refusals().isEmpty()) {
            rs.setResultCd(Soap.OK);
        } else {
            rs.setResultCd(Soap.WARN);
            rs.setErrCd(Soap.PARTIAL);
            rs.setErrTxt(partialText(ev.refusals()));
        }
        return rs;
    }

    @Transactional
    public RequestRefundRs request(RequestRefundRq rq) {
        LocalDateTime now = clock.now();
        Optional<BkgVo> found = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (found.isEmpty()) {
            return requestError(Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        BkgVo booking = found.get();
        String clntRef = rq.getClntRef();
        if (clntRef != null) {
            refundDao.lockClientRef(booking.bkgId(), clntRef);
            Optional<RfndVo> existing = refundDao.findRecentByClientRef(booking.bkgId(), clntRef, now.minusHours(24));
            if (existing.isPresent()) {
                RfndVo old = existing.get();
                RequestRefundRs rs = requestResult(old.rfndRef(), old.reqAmt(), old.pnltyAmt(), old.sts());
                rs.setResultCd(Soap.WARN);
                rs.setErrCd(Soap.DUPLICATE_REF);
                rs.setErrTxt("DUPLICATE CLNTREF " + old.rfndRef());
                return rs;
            }
        }
        Evaluation ev = evaluate(booking, bkgDao.segments(booking.bkgId()), parseSegIds(rq.getSegIds()), now);
        if (ev.lines().isEmpty()) {
            return requestError(refusalCode(ev), refusalText(ev));
        }

        List<Line> done = new ArrayList<>();
        List<Refusal> refusals = new ArrayList<>(ev.refusals());
        String hubCode = null;
        String hubText = null;
        for (Line line : ev.lines()) {
            if (hubCode != null) {
                refusals.add(new Refusal(line.seg().segId(), hubCode, null));
                continue;
            }
            try {
                hub.refund(line.seg().carrCd(), line.seg().tktNo(), line.refund());
                done.add(line);
            } catch (HubUnavailableException | HubRejectedException e) {
                hubCode = Soap.hubCode(e);
                hubText = Soap.hubText(e);
                refusals.add(new Refusal(line.seg().segId(), hubCode, null));
            }
        }
        if (done.isEmpty()) {
            return requestError(hubCode, hubText);
        }

        long total = done.stream().mapToLong(Line::refund).sum();
        long penalties = done.stream().mapToLong(Line::penalty).sum();
        String segIds = done.stream().map(l -> String.valueOf(l.seg().segId())).collect(Collectors.joining(","));
        boolean auto = total <= autoApprovePaise;
        String sts = auto ? "A" : "P";
        String ref = refundDao.insert(booking.bkgId(), segIds, total, penalties, sts, rq.getRsnCd(), clntRef, rq.getReqBy(),
                auto ? "AUTO" : null, now, auto ? now : null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundRef", ref);
        data.put("status", sts);
        data.put("amount", Money.toRupees(total));
        events.publish(EventTypes.REFUND_STATUS_CHANGED, booking.pnr(), booking.corpCd(), data);

        RequestRefundRs rs = requestResult(ref, total, penalties, sts);
        if (refusals.isEmpty()) {
            rs.setResultCd(Soap.OK);
        } else {
            rs.setResultCd(Soap.WARN);
            rs.setErrCd(Soap.PARTIAL);
            rs.setErrTxt(partialText(refusals));
        }
        return rs;
    }

    @Transactional(readOnly = true)
    public GetRefundStatusRs status(GetRefundStatusRq rq) {
        Optional<RfndVo> found = refundDao.findByRef(rq.getRfndRef());
        GetRefundStatusRs rs = new GetRefundStatusRs();
        if (found.isEmpty()) {
            rs.setResultCd(Soap.ERR);
            rs.setErrCd(Soap.PNR_NOT_FOUND);
            rs.setErrTxt("REFUND NOT FOUND");
            return rs;
        }
        RfndVo r = found.get();
        rs.setResultCd(Soap.OK);
        rs.setRfndRef(r.rfndRef());
        rs.setPnr(r.pnr());
        rs.setSegIds(r.segIds());
        rs.setReqAmt(Soap.refundPaise(r.reqAmt()));
        rs.setPnltyAmt(Soap.refundPaise(r.pnltyAmt()));
        rs.setSts(r.sts());
        rs.setRsnCd(r.rsnCd());
        rs.setReqBy(r.reqBy());
        rs.setApprBy(r.apprBy());
        rs.setReqDt(Soap.dateTime(r.reqDt()));
        rs.setUpdDt(Soap.dateTime(r.updDt()));
        return rs;
    }

    /**
     * Works out what each requested segment refunds. With no segments named, every refundable segment of the booking is
     * included and the others are left out silently.
     */
    private Evaluation evaluate(BkgVo booking, List<SegVo> segments, Set<Long> wanted, LocalDateTime now) {
        List<Line> lines = new ArrayList<>();
        List<Refusal> refusals = new ArrayList<>();
        List<SegVo> candidates = new ArrayList<>();
        if (wanted == null) {
            segments.stream().filter(s -> refundable(s, now)).forEach(candidates::add);
        } else {
            for (long segId : wanted) {
                Optional<SegVo> seg = segments.stream().filter(s -> s.segId() == segId).findFirst();
                if (seg.isPresent() && refundable(seg.get(), now)) {
                    candidates.add(seg.get());
                } else {
                    refusals.add(new Refusal(segId, Soap.NOT_REFUNDABLE, NOT_REFUNDABLE_TEXT));
                }
            }
        }
        for (SegVo seg : candidates) {
            Optional<RuleVo> rule = ruleDao.penaltyRule(seg.carrCd(), seg.fareBasis(), clock.today());
            if (rule.isEmpty()) {
                refusals.add(new Refusal(seg.segId(), Soap.NO_FARE_RULE, NO_RULE_TEXT));
                continue;
            }
            long penalty = PenaltyCalc.penalty(seg.baseFare(), rule.get(), booking.platinum(), seg.depDt(), now);
            lines.add(new Line(seg, penalty, seg.baseFare() - penalty + seg.taxAmt()));
        }
        return new Evaluation(lines, refusals);
    }

    private static boolean refundable(SegVo seg, LocalDateTime now) {
        return !"RF".equals(seg.statCd()) && seg.tktNo() != null && seg.depDt().isAfter(now);
    }

    private static Set<Long> parseSegIds(String csv) {
        if (csv == null || csv.isBlank()) {
            return null;
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (String part : csv.split(",")) {
            ids.add(Long.parseLong(part.trim()));
        }
        return ids;
    }

    /** The error code when nothing could be quoted or refunded: the common refusal code, else "not refundable". */
    private static String refusalCode(Evaluation ev) {
        List<String> codes = ev.refusals().stream().map(Refusal::code).distinct().toList();
        return codes.size() == 1 ? codes.get(0) : Soap.NOT_REFUNDABLE;
    }

    private static String refusalText(Evaluation ev) {
        if (ev.refusals().isEmpty()) {
            return "NO REFUNDABLE SEGMENTS";
        }
        return ev.refusals().stream().map(r -> "SEG " + r.segId() + " " + r.text()).collect(Collectors.joining("; "));
    }

    private static String partialText(List<Refusal> refusals) {
        return refusals.stream().map(r -> "SEG " + r.segId() + " " + r.code()).collect(Collectors.joining("; "));
    }

    private static QuoteRefundRs quoteError(String code, String text) {
        QuoteRefundRs rs = new QuoteRefundRs();
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }

    private static RequestRefundRs requestError(String code, String text) {
        RequestRefundRs rs = new RequestRefundRs();
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }

    private static RequestRefundRs requestResult(String ref, long reqAmt, long pnltyAmt, String sts) {
        RequestRefundRs rs = new RequestRefundRs();
        rs.setRfndRef(ref);
        rs.setReqAmt(Soap.refundPaise(reqAmt));
        rs.setPnltyAmt(Soap.refundPaise(pnltyAmt));
        rs.setSts(sts);
        return rs;
    }
}
