package com.bakeyourtrip.refund;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

/** Business outcomes are normal 200 responses: success, warning (partial or duplicate) or business error. */
class RefundResultBehaviourTest extends AbstractSoapTest {

    private static final LocalDateTime FAR = LocalDateTime.of(2026, 12, 10, 10, 0);

    @BeforeEach
    void rules() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        fixture.rule("Z1", "ZTZ", 0.00, 0);
    }

    private static String ticket(long segId) {
        return String.format("901%010d", segId);
    }

    private void booking(long id, String pnr, String corp) {
        fixture.booking(id, pnr, corp, "HK", 1000000, 0);
    }

    private void segment(long id, long bkg, int no, long base, long tax, String status, LocalDateTime departure, String basis) {
        fixture.segment(id, bkg, no, "Z1", "Z1 41" + no, departure, departure.plusHours(2), basis, base, tax, status, ticket(id));
    }

    private Answer request(String pnr, String segIds, String clntRef) {
        return soap.call("<b:RequestRefundRq><b:Pnr>" + pnr + "</b:Pnr><b:SegIds>" + segIds + "</b:SegIds><b:RsnCd>VOL</b:RsnCd>"
                + "<b:ReqBy>desk</b:ReqBy>" + (clntRef == null ? "" : "<b:ClntRef>" + clntRef + "</b:ClntRef>") + "</b:RequestRefundRq>");
    }

    private int refundCount(long bkgId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM RFND_REQ WHERE BKG_ID = ?", Integer.class, bkgId);
    }

    @Test
    void aRefundedSegmentIsABusinessErrorWithHttp200() {
        booking(900001, "ZT1001", "KSTL");
        segment(900101, 900001, 1, 800000, 100000, "RF", FAR, "ZTA");
        Answer answer = request("ZT1001", "900101", null);
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-104");
        assertThat(answer.text("ErrTxt")).contains("900101");
        assertThat(refundCount(900001)).isZero();
        verify(hub, never()).refund(anyString(), anyString(), anyLong());
    }

    @Test
    void aSegmentThatHasAlreadyFlownIsNotRefundable() {
        booking(900002, "ZT1002", "KSTL");
        segment(900102, 900002, 1, 800000, 100000, "HK", LocalDateTime.of(2026, 11, 28, 10, 0), "ZTA");
        Answer answer = request("ZT1002", "900102", null);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-104");
    }

    @Test
    void whenSomeSegmentsAreRefusedTheOthersAreRefundedAndTheAnswerIsAWarning() {
        booking(900003, "ZT1003", "KSTL");
        segment(900103, 900003, 1, 800000, 100000, "RF", FAR, "ZTA");
        segment(900113, 900003, 2, 800000, 100000, "HK", FAR.plusDays(3), "ZTA");
        Answer answer = request("ZT1003", "900103,900113", null);
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("W");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-117");
        assertThat(answer.text("ErrTxt")).contains("SEG 900103 RF-104");
        assertThat(answer.text("RfndRef")).matches("RF[0-9]{8}");
        assertThat(jdbc.queryForObject("SELECT SEG_IDS FROM RFND_REQ WHERE BKG_ID = 900003", String.class)).isEqualTo("900113");
        verify(hub).refund("Z1", ticket(900113), 820000);
        verify(hub, never()).refund(anyString(), eq(ticket(900103)), anyLong());
    }

    @Test
    void anUnknownPnrIsABusinessError() {
        Answer answer = request("ZT9999", "1", null);
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ErrCd")).isEqualTo("RF-101");
    }

    @Test
    void aDeletedBookingIsNotFound() {
        booking(900004, "ZT1004", "KSTL");
        segment(900104, 900004, 1, 800000, 100000, "HK", FAR, "ZTA");
        jdbc.update("UPDATE BKG_HDR SET DEL_FLG = 'Y' WHERE BKG_ID = 900004");
        assertThat(request("ZT1004", "900104", null).text("ErrCd")).isEqualTo("RF-101");
    }

    @Test
    void theSameClientReferenceWithinADayReturnsTheFirstRefund() {
        booking(900005, "ZT1005", "KSTL");
        segment(900105, 900005, 1, 800000, 100000, "HK", FAR, "ZTA");
        Answer first = request("ZT1005", "900105", "8f14e45f-ea2c-4c3e-9b1d-1b2f6c8a0d11");
        Answer second = request("ZT1005", "900105", "8f14e45f-ea2c-4c3e-9b1d-1b2f6c8a0d11");
        assertThat(first.text("ResultCd")).isEqualTo("S");
        assertThat(second.text("ResultCd")).isEqualTo("W");
        assertThat(second.text("ErrCd")).isEqualTo("RF-109");
        assertThat(second.text("RfndRef")).isEqualTo(first.text("RfndRef"));
        assertThat(refundCount(900005)).isEqualTo(1);
    }

    @Test
    void withoutAClientReferenceEveryCallCreatesARefund() {
        booking(900006, "ZT1006", "KSTL");
        segment(900106, 900006, 1, 800000, 100000, "HK", FAR, "ZTA");
        Answer first = request("ZT1006", "900106", null);
        Answer second = request("ZT1006", "900106", null);
        assertThat(first.text("RfndRef")).isNotEqualTo(second.text("RfndRef"));
        assertThat(refundCount(900006)).isEqualTo(2);
    }

    @Test
    void aClientReferenceOlderThanADayOrWithdrawnDoesNotMatch() {
        booking(900007, "ZT1007", "KSTL");
        segment(900107, 900007, 1, 800000, 100000, "HK", FAR, "ZTA");
        LocalDateTime now = LocalDateTime.of(LocalDate.of(2026, 12, 1), LocalTime.now(ZoneId.of("Asia/Kolkata")));
        fixture.refundRequest("RF90000001", 900007, "900107", 820000, 80000, "A", "ref-old", now.minusHours(26));
        fixture.refundRequest("RF90000002", 900007, "900107", 820000, 80000, "X", "ref-withdrawn", now.minusHours(1));
        Answer old = request("ZT1007", "900107", "ref-old");
        Answer withdrawn = request("ZT1007", "900107", "ref-withdrawn");
        assertThat(old.text("ResultCd")).isEqualTo("S");
        assertThat(withdrawn.text("ResultCd")).isEqualTo("S");
        assertThat(refundCount(900007)).isEqualTo(4);
    }

    @Test
    void aClientReferenceOnADifferentBookingDoesNotMatch() {
        booking(900008, "ZT1008", "KSTL");
        segment(900108, 900008, 1, 800000, 100000, "HK", FAR, "ZTA");
        booking(900009, "ZT1009", "KSTL");
        segment(900109, 900009, 1, 800000, 100000, "HK", FAR, "ZTA");
        request("ZT1008", "900108", "shared-ref");
        assertThat(request("ZT1009", "900109", "shared-ref").text("ResultCd")).isEqualTo("S");
    }

    @Test
    void refundsUpToTheThresholdAreApprovedAutomatically() {
        booking(900010, "ZT1010", "KSTL");
        segment(900110, 900010, 1, 900000, 100000, "HK", FAR, "ZTZ");
        Answer answer = request("ZT1010", "900110", null);
        assertThat(answer.xpath("string(//*[local-name()='ReqAmt'])")).isEqualTo("1000000");
        assertThat(answer.text("Sts")).isEqualTo("A");
        Map<String, Object> row = jdbc.queryForMap("SELECT STS, APPR_BY, UPD_DT FROM RFND_REQ WHERE BKG_ID = 900010");
        assertThat(row.get("sts").toString().trim()).isEqualTo("A");
        assertThat(row.get("appr_by")).isEqualTo("AUTO");
        assertThat(row.get("upd_dt")).isNotNull();
    }

    @Test
    void largerRefundsWaitForApproval() {
        booking(900011, "ZT1011", "KSTL");
        segment(900111, 900011, 1, 900100, 100000, "HK", FAR, "ZTZ");
        Answer answer = request("ZT1011", "900111", null);
        assertThat(answer.xpath("string(//*[local-name()='ReqAmt'])")).isEqualTo("1000100");
        assertThat(answer.text("Sts")).isEqualTo("P");
        Map<String, Object> row = jdbc.queryForMap("SELECT APPR_BY, UPD_DT FROM RFND_REQ WHERE BKG_ID = 900011");
        assertThat(row.get("appr_by")).isNull();
        assertThat(row.get("upd_dt")).isNull();
    }

    @Test
    void aHubTimeoutIsAnAirlineUnavailableErrorAndNothingIsRecorded() {
        booking(900012, "ZT1012", "KSTL");
        segment(900112, 900012, 1, 800000, 100000, "HK", FAR, "ZTA");
        when(hub.refund(anyString(), anyString(), anyLong())).thenThrow(new HubUnavailableException("timed out after 15000 ms"));
        Answer answer = request("ZT1012", "900112", null);
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-130");
        assertThat(refundCount(900012)).isZero();
    }

    @Test
    void aHubRejectionIsAnAirlineRejectedError() {
        booking(900013, "ZT1013", "KSTL");
        segment(900113, 900013, 1, 800000, 100000, "HK", FAR, "ZTA");
        when(hub.refund(anyString(), anyString(), anyLong())).thenThrow(new HubRejectedException("TICKET_FLOWN", "ticket already used"));
        Answer answer = request("ZT1013", "900113", null);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-120");
        assertThat(refundCount(900013)).isZero();
    }

    @Test
    void whenTheHubFailsPartWayTheRefundedSegmentsAreKept() {
        booking(900014, "ZT1014", "KSTL");
        segment(900114, 900014, 1, 800000, 100000, "HK", FAR, "ZTA");
        segment(900124, 900014, 2, 800000, 100000, "HK", FAR.plusDays(2), "ZTA");
        when(hub.refund(eq("Z1"), eq(ticket(900124)), anyLong())).thenThrow(new HubUnavailableException("timed out"));
        Answer answer = request("ZT1014", "900114,900124", null);
        assertThat(answer.text("ResultCd")).isEqualTo("W");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-117");
        assertThat(answer.text("ErrTxt")).contains("SEG 900124 RF-130");
        assertThat(jdbc.queryForObject("SELECT SEG_IDS FROM RFND_REQ WHERE BKG_ID = 900014", String.class)).isEqualTo("900114");
    }

    @Test
    void aRequestAnnouncesTheRefundStatus() {
        booking(900015, "ZT1015", "KSTL");
        segment(900115, 900015, 1, 800000, 100000, "HK", FAR, "ZTA");
        Answer answer = request("ZT1015", "900115", null);
        List<Map<String, Object>> events = jdbc.queryForList(
                "SELECT EVT_TYP, CORP_CD, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE PNR = 'ZT1015'");
        assertThat(events).hasSize(1);
        assertThat(events.get(0).get("evt_typ")).isEqualTo("refund.status_changed");
        assertThat(events.get(0).get("corp_cd").toString().trim()).isEqualTo("KSTL");
        assertThat(events.get(0).get("payload").toString()).contains(answer.text("RfndRef")).contains("\"status\": \"A\"")
                .contains("\"amount\": \"8200.00\"");
    }

    @Test
    void theStatusOfARefundCanBeRead() {
        booking(900016, "ZT1016", "KSTL");
        segment(900116, 900016, 1, 800000, 100000, "HK", FAR, "ZTA");
        String ref = request("ZT1016", "900116", null).text("RfndRef");
        Answer status = soap.call("<b:GetRefundStatusRq><b:RfndRef>" + ref + "</b:RfndRef></b:GetRefundStatusRq>");
        assertThat(status.text("ResultCd")).isEqualTo("S");
        assertThat(status.text("Pnr")).isEqualTo("ZT1016");
        assertThat(status.text("Sts")).isEqualTo("A");
        assertThat(status.text("SegIds")).isEqualTo("900116");
        assertThat(status.text("ReqBy")).isEqualTo("desk");
        assertThat(status.xpath("string(//*[local-name()='ReqAmt'])")).isEqualTo("820000");
        assertThat(status.text("ReqDt")).endsWith("+05:30");
        Answer unknown = soap.call("<b:GetRefundStatusRq><b:RfndRef>RF99999999</b:RfndRef></b:GetRefundStatusRq>");
        assertThat(unknown.status()).isEqualTo(200);
        assertThat(unknown.text("ResultCd")).isEqualTo("E");
    }

    @Test
    void aQuoteIsReadOnlyAndNeedsTheHubToBeUp() {
        booking(900017, "ZT1017", "KSTL");
        segment(900117, 900017, 1, 800000, 100000, "HK", FAR, "ZTA");
        Answer ok = soap.call("<b:QuoteRefundRq><b:Pnr>ZT1017</b:Pnr><b:SegIds>900117</b:SegIds></b:QuoteRefundRq>");
        assertThat(ok.text("ResultCd")).isEqualTo("S");
        assertThat(refundCount(900017)).isZero();
        when(hub.flightStatus(anyString(), anyString(), org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenThrow(new HubUnavailableException("timed out"));
        Answer down = soap.call("<b:QuoteRefundRq><b:Pnr>ZT1017</b:Pnr></b:QuoteRefundRq>");
        assertThat(down.status()).isEqualTo(200);
        assertThat(down.text("ResultCd")).isEqualTo("E");
        assertThat(down.text("ErrCd")).isEqualTo("RF-130");
    }

    @Test
    void aQuoteWithRefusedSegmentsIsAWarning() {
        booking(900018, "ZT1018", "KSTL");
        segment(900118, 900018, 1, 800000, 100000, "RF", FAR, "ZTA");
        segment(900128, 900018, 2, 800000, 100000, "HK", FAR.plusDays(1), "ZTA");
        Answer answer = soap.call("<b:QuoteRefundRq><b:Pnr>ZT1018</b:Pnr><b:SegIds>900118,900128</b:SegIds></b:QuoteRefundRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("W");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-117");
        assertThat(answer.count("Seg")).isEqualTo(1);
    }

    @Test
    void aSegmentWithoutAFareRuleIsReportedAsSuch() {
        booking(900019, "ZT1019", "KSTL");
        segment(900119, 900019, 1, 800000, 100000, "HK", FAR, "ZTQ");
        Answer answer = request("ZT1019", "900119", null);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("FR-201");
    }
}
