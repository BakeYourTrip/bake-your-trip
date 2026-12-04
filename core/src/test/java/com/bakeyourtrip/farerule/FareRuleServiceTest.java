package com.bakeyourtrip.farerule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

class FareRuleServiceTest extends AbstractSoapTest {

    @Test
    void rulesCanBeFoundByCarrierAndFareBasis() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        Answer answer = soap.call("<b:GetFareRulesRq><b:CarrCd>Z1</b:CarrCd><b:FareBasis>ZTA</b:FareBasis></b:GetFareRulesRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.text("CarrCd")).isEqualTo("Z1");
        assertThat(answer.text("RlCat")).isEqualTo("16");
        assertThat(answer.text("CnxPct")).isEqualTo("10.00");
        assertThat(answer.xpath("string(//*[local-name()='CnxCap'])")).isEqualTo("300000");
        assertThat(answer.xpath("string(//*[local-name()='CnxCap']/@cur)")).isEqualTo("INR");
        assertThat(answer.text("EffFrom")).isEqualTo("2024-01-01");
    }

    @Test
    void thePublishedTextIsReturnedAsStored() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        jdbc.update("UPDATE FARE_RL SET RL_TXT = 'Cancellation: 10% of total fare, maximum INR 3,000 per booking' WHERE FARE_BASIS = 'ZTA'");
        Answer answer = soap.call("<b:GetFareRulesRq><b:CarrCd>Z1</b:CarrCd><b:FareBasis>ZTA</b:FareBasis></b:GetFareRulesRq>");
        assertThat(answer.text("RlTxt")).isEqualTo("Cancellation: 10% of total fare, maximum INR 3,000 per booking");
    }

    @Test
    void rulesCanBeFoundByPnr() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        fixture.rule("Z1", "ZTB", 25.00, 600000);
        fixture.booking(900001, "ZT2001", "KSTL", "HK", 1000000, 0);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 10, 10, 0);
        fixture.segment(900101, 900001, 1, "Z1", "Z1 412", dep, dep.plusHours(2), "ZTA", 800000, 100000, "HK", "9010000900101");
        Answer answer = soap.call("<b:GetFareRulesRq><b:Pnr>ZT2001</b:Pnr></b:GetFareRulesRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.count("Rule")).isEqualTo(1);
        assertThat(answer.text("FareBasis")).isEqualTo("ZTA");
    }

    @Test
    void anExpiredRuleIsNotReturned() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        jdbc.update("UPDATE FARE_RL SET EFF_TO = '2026-11-30' WHERE FARE_BASIS = 'ZTA'");
        Answer answer = soap.call("<b:GetFareRulesRq><b:CarrCd>Z1</b:CarrCd><b:FareBasis>ZTA</b:FareBasis></b:GetFareRulesRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("FR-201");
    }

    @Test
    void anUnknownFareBasisHasNoRule() {
        Answer answer = soap.call("<b:GetFareRulesRq><b:CarrCd>Z2</b:CarrCd><b:FareBasis>ZTNONE</b:FareBasis></b:GetFareRulesRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ErrCd")).isEqualTo("FR-201");
    }

    @Test
    void anUnknownPnrIsABusinessError() {
        Answer answer = soap.call("<b:GetFareRulesRq><b:Pnr>ZT9998</b:Pnr></b:GetFareRulesRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ErrCd")).isEqualTo("RF-101");
    }

    @Test
    void penaltiesRoundDownToWholeRupees() {
        RuleVo rule = new RuleVo("Z1", "ZTA", "16", new java.math.BigDecimal("10.00"), 300000, "", null, null);
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 8, 0);
        LocalDateTime dep = LocalDateTime.of(2026, 12, 10, 8, 0);
        assertThat(PenaltyCalc.penalty(833350, rule, false, dep, now)).isEqualTo(83300);
        assertThat(PenaltyCalc.penalty(10_000_000, rule, false, dep, now)).isEqualTo(300000);
        assertThat(PenaltyCalc.penalty(833350, rule, true, dep, now)).isZero();
        assertThat(PenaltyCalc.penalty(833350, rule, true, now.plusHours(71), now)).isEqualTo(83300);
        assertThat(PenaltyCalc.penalty(833350, rule, true, now.plusHours(72), now)).isZero();
    }
}
