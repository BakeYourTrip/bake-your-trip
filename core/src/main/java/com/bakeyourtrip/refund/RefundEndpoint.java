package com.bakeyourtrip.refund;

import com.bakeyourtrip.ws.WsConfig;
import com.bakeyourtrip.ws.gen.GetRefundStatusRq;
import com.bakeyourtrip.ws.gen.GetRefundStatusRs;
import com.bakeyourtrip.ws.gen.QuoteRefundRq;
import com.bakeyourtrip.ws.gen.QuoteRefundRs;
import com.bakeyourtrip.ws.gen.RequestRefundRq;
import com.bakeyourtrip.ws.gen.RequestRefundRs;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class RefundEndpoint {

    private final RefundSvc svc;

    public RefundEndpoint(RefundSvc svc) {
        this.svc = svc;
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "QuoteRefundRq")
    @ResponsePayload
    public QuoteRefundRs quoteRefund(@RequestPayload QuoteRefundRq rq) {
        return svc.quote(rq);
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "RequestRefundRq")
    @ResponsePayload
    public RequestRefundRs requestRefund(@RequestPayload RequestRefundRq rq) {
        return svc.request(rq);
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "GetRefundStatusRq")
    @ResponsePayload
    public GetRefundStatusRs getRefundStatus(@RequestPayload GetRefundStatusRq rq) {
        return svc.status(rq);
    }
}
