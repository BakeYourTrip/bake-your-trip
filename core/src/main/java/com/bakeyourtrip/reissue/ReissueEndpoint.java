package com.bakeyourtrip.reissue;

import com.bakeyourtrip.ws.WsConfig;
import com.bakeyourtrip.ws.gen.QuoteReissueRq;
import com.bakeyourtrip.ws.gen.QuoteReissueRs;
import com.bakeyourtrip.ws.gen.ReissueTicketRq;
import com.bakeyourtrip.ws.gen.ReissueTicketRs;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class ReissueEndpoint {

    private final ReissueService service;

    public ReissueEndpoint(ReissueService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "QuoteReissueRq")
    @ResponsePayload
    public QuoteReissueRs quoteReissue(@RequestPayload QuoteReissueRq rq) {
        return service.quote(rq);
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "ReissueTicketRq")
    @ResponsePayload
    public ReissueTicketRs reissueTicket(@RequestPayload ReissueTicketRq rq) {
        return service.reissue(rq);
    }
}
