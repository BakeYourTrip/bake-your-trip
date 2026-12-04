package com.bakeyourtrip.farerule;

import java.util.List;
import java.util.Optional;

import com.bakeyourtrip.common.BusinessClock;
import com.bakeyourtrip.refund.BkgDao;
import com.bakeyourtrip.refund.BkgVo;
import com.bakeyourtrip.ws.Soap;
import com.bakeyourtrip.ws.gen.FrRule;
import com.bakeyourtrip.ws.gen.GetFareRulesRq;
import com.bakeyourtrip.ws.gen.GetFareRulesRs;
import org.springframework.stereotype.Service;

@Service
public class FareRuleSvc {

    private final FareRuleDao ruleDao;
    private final BkgDao bkgDao;
    private final BusinessClock clock;

    public FareRuleSvc(FareRuleDao ruleDao, BkgDao bkgDao, BusinessClock clock) {
        this.ruleDao = ruleDao;
        this.bkgDao = bkgDao;
        this.clock = clock;
    }

    public GetFareRulesRs getFareRules(GetFareRulesRq rq) {
        List<RuleVo> rules;
        if (rq.getPnr() != null) {
            Optional<BkgVo> booking = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
            if (booking.isEmpty()) {
                return error(Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
            }
            rules = ruleDao.penaltyRulesForBooking(booking.get().bkgId(), clock.today());
        } else {
            rules = ruleDao.penaltyRules(rq.getCarrCd().trim().toUpperCase(), rq.getFareBasis().trim(), clock.today());
        }
        if (rules.isEmpty()) {
            return error(Soap.NO_FARE_RULE, "NO FARE RULE");
        }
        GetFareRulesRs rs = new GetFareRulesRs();
        rs.setResultCd(Soap.OK);
        for (RuleVo rule : rules) {
            FrRule out = new FrRule();
            out.setCarrCd(rule.carrCd());
            out.setFareBasis(rule.fareBasis());
            out.setRlCat(rule.rlCat());
            out.setCnxPct(rule.cnxPct());
            out.setCnxCap(Soap.fareRulePaise(rule.cnxCap()));
            out.setRlTxt(rule.rlTxt());
            out.setEffFrom(Soap.date(rule.effFrom()));
            out.setEffTo(Soap.date(rule.effTo()));
            rs.getRule().add(out);
        }
        return rs;
    }

    private static GetFareRulesRs error(String code, String text) {
        GetFareRulesRs rs = new GetFareRulesRs();
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }
}
