package com.bakeyourtrip.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

class PaymentServiceTest extends AbstractSoapTest {

    @BeforeEach
    void booking() {
        fixture.booking(900001, "ZT5001", "KSTL", "HK", 900000, 0);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 10, 10, 0);
        fixture.segment(900101, 900001, 1, "Z1", "Z1 412", dep, dep.plusHours(2), "ZTA", 800000, 100000, "HK", "9010000900101");
        fixture.booking(900002, "ZT5002", null, "HK", 900000, 0);
    }

    @Test
    void paymentsAreListedOldestFirstWithPaiseAmounts() {
        fixture.payment(900011, 900001, "RZP", 900000, "F");
        fixture.payment(900012, 900001, "RZP", 900000, "S");
        Answer answer = soap.call("<b:GetPaymentsRq><b:Pnr>ZT5001</b:Pnr></b:GetPaymentsRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.count("Payment")).isEqualTo(2);
        assertThat(answer.xpath("string(//*[local-name()='Payment'][1]/*[local-name()='TxnSts'])")).isEqualTo("F");
        assertThat(answer.xpath("string(//*[local-name()='Payment'][2]/*[local-name()='Amt'])")).isEqualTo("900000");
        assertThat(answer.xpath("string(//*[local-name()='Payment'][2]/*[local-name()='Amt']/@cur)")).isEqualTo("INR");
        assertThat(answer.xpath("string(//*[local-name()='Payment'][1]/*[local-name()='TxnDt'])")).isEqualTo("2026-11-20T09:01:00+05:30");
    }

    @Test
    void aBookingWithoutPaymentsIsABusinessError() {
        Answer answer = soap.call("<b:GetPaymentsRq><b:Pnr>ZT5002</b:Pnr></b:GetPaymentsRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("PY-501");
    }

    @Test
    void theRefundLedgerListsCreditsAndReversals() {
        fixture.refundRequest("RF90000010", 900001, "900101", 820000, 80000, "D");
        fixture.ledger(900021, "RF90000010", 900001, "CR", 820000, "P");
        fixture.ledger(900022, "RF90000010", 900001, "RV", 820000, "P");
        Answer answer = soap.call("<b:GetRefundLedgerRq><b:Pnr>ZT5001</b:Pnr></b:GetRefundLedgerRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.count("Ledger")).isEqualTo(2);
        assertThat(answer.xpath("string(//*[local-name()='Ledger'][1]/*[local-name()='TxnTyp'])")).isEqualTo("CR");
        assertThat(answer.xpath("string(//*[local-name()='Ledger'][2]/*[local-name()='TxnTyp'])")).isEqualTo("RV");
        assertThat(answer.xpath("string(//*[local-name()='Ledger'][1]/*[local-name()='CrAmt'])")).isEqualTo("820000");
        assertThat(answer.xpath("string(//*[local-name()='Ledger'][1]/*[local-name()='RfndRef'])")).isEqualTo("RF90000010");
    }

    @Test
    void aBookingWithoutLedgerRowsIsABusinessError() {
        Answer answer = soap.call("<b:GetRefundLedgerRq><b:Pnr>ZT5001</b:Pnr></b:GetRefundLedgerRq>");
        assertThat(answer.text("ErrCd")).isEqualTo("PY-501");
    }

    @Test
    void anUnknownPnrIsABusinessError() {
        assertThat(soap.call("<b:GetPaymentsRq><b:Pnr>ZT9995</b:Pnr></b:GetPaymentsRq>").text("ErrCd")).isEqualTo("RF-101");
        assertThat(soap.call("<b:GetRefundLedgerRq><b:Pnr>ZT9995</b:Pnr></b:GetRefundLedgerRq>").text("ErrCd")).isEqualTo("RF-101");
    }
}
