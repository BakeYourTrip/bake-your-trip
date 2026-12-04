package com.bakeyourtrip.payment;

import com.bakeyourtrip.ws.WsConfig;
import com.bakeyourtrip.ws.gen.GetPaymentsRq;
import com.bakeyourtrip.ws.gen.GetPaymentsRs;
import com.bakeyourtrip.ws.gen.GetRefundLedgerRq;
import com.bakeyourtrip.ws.gen.GetRefundLedgerRs;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class PaymentEndpoint {

    private final PaymentService service;

    public PaymentEndpoint(PaymentService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "GetPaymentsRq")
    @ResponsePayload
    public GetPaymentsRs getPayments(@RequestPayload GetPaymentsRq rq) {
        return service.getPayments(rq);
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "GetRefundLedgerRq")
    @ResponsePayload
    public GetRefundLedgerRs getRefundLedger(@RequestPayload GetRefundLedgerRq rq) {
        return service.getRefundLedger(rq);
    }
}
