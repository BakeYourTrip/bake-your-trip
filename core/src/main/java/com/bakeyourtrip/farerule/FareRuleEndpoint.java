package com.bakeyourtrip.farerule;

import com.bakeyourtrip.ws.WsConfig;
import com.bakeyourtrip.ws.gen.GetFareRulesRq;
import com.bakeyourtrip.ws.gen.GetFareRulesRs;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class FareRuleEndpoint {

    private final FareRuleSvc svc;

    public FareRuleEndpoint(FareRuleSvc svc) {
        this.svc = svc;
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "GetFareRulesRq")
    @ResponsePayload
    public GetFareRulesRs getFareRules(@RequestPayload GetFareRulesRq rq) {
        return svc.getFareRules(rq);
    }
}
