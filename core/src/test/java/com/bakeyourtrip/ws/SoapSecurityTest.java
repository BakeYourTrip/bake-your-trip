package com.bakeyourtrip.ws;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

class SoapSecurityTest extends AbstractSoapTest {

    private static final String FARE_RULES = "<b:GetFareRulesRq><b:CarrCd>Z1</b:CarrCd><b:FareBasis>NOPE</b:FareBasis></b:GetFareRulesRq>";

    @Test
    void aKnownUserWithTheRightPasswordIsServed() {
        Answer answer = soap.call(FARE_RULES);
        assertThat(answer.status()).as(answer.body()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("FR-201");
    }

    @Test
    void aWrongPasswordIsAFault() {
        Answer answer = soap.post(SoapClient.envelope("INTG01", "not-the-password", FARE_RULES));
        assertThat(answer.status()).isEqualTo(500);
        assertThat(answer.text("faultcode")).endsWith("Client");
        assertThat(answer.body()).contains("FailedAuthentication");
    }

    @Test
    void anUnknownUserIsAFault() {
        Answer answer = soap.post(SoapClient.envelope("NOBODY", "intg01-dev", FARE_RULES));
        assertThat(answer.status()).isEqualTo(500);
        assertThat(answer.body()).contains("FailedAuthentication");
    }

    @Test
    void aMissingTokenIsAFault() {
        Answer answer = soap.post(SoapClient.envelope(null, null, FARE_RULES));
        assertThat(answer.status()).isEqualTo(500);
        assertThat(answer.text("faultcode")).endsWith("Client");
    }

    @Test
    void aRequestThatBreaksTheSchemaIsAClientFault() {
        Answer answer = soap.call("<b:RequestRefundRq><b:Pnr>K7Q2ZP</b:Pnr></b:RequestRefundRq>");
        assertThat(answer.status()).isEqualTo(500);
        assertThat(answer.text("faultcode")).endsWith("Client");
    }

    @Test
    void anUnknownReasonCodeBreaksTheSchema() {
        Answer answer = soap.call("<b:RequestRefundRq><b:Pnr>K7Q2ZP</b:Pnr><b:SegIds>1</b:SegIds><b:RsnCd>XYZ</b:RsnCd>"
                + "<b:ReqBy>desk</b:ReqBy></b:RequestRefundRq>");
        assertThat(answer.status()).isEqualTo(500);
    }

    @Test
    void everyServiceHasAWsdl() {
        List<String> operations = List.of("QuoteRefund RequestRefund GetRefundStatus", "GetFareRules", "CancelBooking CancelSegment",
                "QuoteReissue ReissueTicket", "GetPayments GetRefundLedger");
        List<String> services = List.of("RefundService", "FareRuleService", "CancellationService", "ReissueService", "PaymentService");
        for (int i = 0; i < services.size(); i++) {
            Answer wsdl = soap.get("/ws/" + services.get(i) + ".wsdl");
            assertThat(wsdl.status()).as(services.get(i)).isEqualTo(200);
            assertThat(wsdl.body()).contains("urn:byt:core:v1");
            for (String operation : operations.get(i).split(" ")) {
                assertThat(wsdl.body()).as(operation).contains("name=\"" + operation + "\"");
            }
            assertThat(wsdl.body()).contains("/ws");
        }
    }
}
