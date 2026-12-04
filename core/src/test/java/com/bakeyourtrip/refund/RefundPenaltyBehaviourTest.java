package com.bakeyourtrip.refund;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

/** Refund penalties are computed per segment on the base fare; taxes come back in full and the convenience fee never does. */
class RefundPenaltyBehaviourTest extends AbstractSoapTest {

    private static final LocalDateTime FAR = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final LocalDateTime NEAR = LocalDateTime.of(2026, 12, 2, 9, 0);

    @BeforeEach
    void rules() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        fixture.rule("Z1", "ZTB", 25.00, 600000);
    }

    private void booking(long id, String pnr, String corp, long base, long tax, LocalDateTime departure, String basis) {
        fixture.booking(id, pnr, corp, "HK", base + tax + 39900, 39900);
        fixture.segment(id + 100, id, 1, "Z1", "Z1 412", departure, departure.plusHours(2), basis, base, tax, "HK", String.format("901%010d", id));
    }

    private Answer quote(String pnr) {
        return soap.call("<b:QuoteRefundRq><b:Pnr>" + pnr + "</b:Pnr></b:QuoteRefundRq>");
    }

    @Test
    void standardTierPaysTheRulePercentageOfTheBaseFare() {
        booking(900001, "ZT0001", "KSTL", 800000, 125000, FAR, "ZTA");
        Answer answer = quote("ZT0001");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("80000");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='RfndAmt'])")).isEqualTo("845000");
        assertThat(answer.xpath("string(//*[local-name()='QuoteRefundRs']/*[local-name()='ReqAmt'])")).isEqualTo("845000");
        assertThat(answer.xpath("string(//*[local-name()='QuoteRefundRs']/*[local-name()='ReqAmt']/@cur)")).isEqualTo("INR");
    }

    @Test
    void thePenaltyIsRoundedDownToWholeRupees() {
        booking(900002, "ZT0002", "KSTL", 833350, 100000, FAR, "ZTA");
        Answer answer = quote("ZT0002");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("83300");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='RfndAmt'])")).isEqualTo("850050");
    }

    @Test
    void thePenaltyIsCappedPerSegment() {
        booking(900003, "ZT0003", "KSTL", 4000000, 400000, FAR, "ZTB");
        Answer answer = quote("ZT0003");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("600000");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='RfndAmt'])")).isEqualTo("3800000");
    }

    @Test
    void theCapAppliesToEachSegmentOfABooking() {
        fixture.booking(900004, "ZT0004", "KSTL", "HK", 8800000, 39900);
        fixture.segment(900104, 900004, 1, "Z1", "Z1 412", FAR, FAR.plusHours(2), "ZTB", 4000000, 400000, "HK", "9010000009001");
        fixture.segment(900105, 900004, 2, "Z1", "Z1 413", FAR.plusDays(5), FAR.plusDays(5).plusHours(2), "ZTB", 4000000, 400000, "HK", "9010000009002");
        Answer answer = quote("ZT0004");
        assertThat(answer.xpath("string(//*[local-name()='QuoteRefundRs']/*[local-name()='PnltyAmt'])")).isEqualTo("1200000");
        assertThat(answer.xpath("string(//*[local-name()='QuoteRefundRs']/*[local-name()='ReqAmt'])")).isEqualTo("7600000");
        assertThat(answer.count("Seg")).isEqualTo(2);
    }

    @Test
    void platinumAccountsPayNoPenaltyWhenRequestingThreeDaysOrMoreAhead() {
        booking(900005, "ZT0005", "MRDN", 800000, 125000, FAR, "ZTA");
        Answer answer = quote("ZT0005");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("0");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='RfndAmt'])")).isEqualTo("925000");
    }

    @Test
    void platinumAccountsPayThePenaltyInsideSeventyTwoHours() {
        booking(900006, "ZT0006", "MRDN", 800000, 125000, NEAR, "ZTA");
        Answer answer = quote("ZT0006");
        assertThat(answer.xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("80000");
    }

    @Test
    void goldAccountsAndConsumersGetNoWaiver() {
        booking(900007, "ZT0007", "CRST", 800000, 125000, FAR, "ZTA");
        booking(900008, "ZT0008", null, 800000, 125000, FAR, "ZTA");
        assertThat(quote("ZT0007").xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("80000");
        assertThat(quote("ZT0008").xpath("string(//*[local-name()='Seg']/*[local-name()='PnltyAmt'])")).isEqualTo("80000");
    }

    @Test
    void theConvenienceFeeIsNeverRefunded() {
        booking(900009, "ZT0009", null, 800000, 125000, FAR, "ZTA");
        Answer answer = quote("ZT0009");
        long total = Long.parseLong(answer.xpath("string(//*[local-name()='QuoteRefundRs']/*[local-name()='ReqAmt'])"));
        long paid = jdbc.queryForObject("SELECT TOT_AMT FROM BKG_HDR WHERE BKG_ID = 900009", Long.class);
        assertThat(paid - total).isEqualTo(80000 + 39900);
    }

    @Test
    void aRequestRecordsThePenaltyAndTheRefundAmount() {
        booking(900010, "ZT0010", "KSTL", 800000, 125000, FAR, "ZTA");
        Answer answer = soap.call("<b:RequestRefundRq><b:Pnr>ZT0010</b:Pnr><b:SegIds>900110</b:SegIds><b:RsnCd>VOL</b:RsnCd>"
                + "<b:ReqBy>desk</b:ReqBy></b:RequestRefundRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.text("RfndRef")).matches("RF[0-9]{8}");
        assertThat(answer.xpath("string(//*[local-name()='ReqAmt'])")).isEqualTo("845000");
        assertThat(answer.xpath("string(//*[local-name()='PnltyAmt'])")).isEqualTo("80000");
        assertThat(jdbc.queryForObject("SELECT PNLTY_AMT FROM RFND_REQ WHERE BKG_ID = 900010", Long.class)).isEqualTo(80000);
    }
}
