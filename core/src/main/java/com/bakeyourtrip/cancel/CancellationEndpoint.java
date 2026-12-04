package com.bakeyourtrip.cancel;

import com.bakeyourtrip.ws.WsConfig;
import com.bakeyourtrip.ws.gen.CancelBookingRq;
import com.bakeyourtrip.ws.gen.CancelBookingRs;
import com.bakeyourtrip.ws.gen.CancelSegmentRq;
import com.bakeyourtrip.ws.gen.CancelSegmentRs;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
public class CancellationEndpoint {

    private final CancellationService service;

    public CancellationEndpoint(CancellationService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "CancelBookingRq")
    @ResponsePayload
    public CancelBookingRs cancelBooking(@RequestPayload CancelBookingRq rq) {
        return service.cancelBooking(rq);
    }

    @PayloadRoot(namespace = WsConfig.NAMESPACE, localPart = "CancelSegmentRq")
    @ResponsePayload
    public CancelSegmentRs cancelSegment(@RequestPayload CancelSegmentRq rq) {
        return service.cancelSegment(rq);
    }
}
