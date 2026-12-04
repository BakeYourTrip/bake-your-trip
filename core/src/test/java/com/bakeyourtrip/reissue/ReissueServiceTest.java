package com.bakeyourtrip.reissue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

class ReissueServiceTest extends AbstractSoapTest {

    private static final LocalDateTime FAR = LocalDateTime.of(2026, 12, 10, 10, 0);

    @BeforeEach
    void booking() {
        fixture.rule("Z1", "ZTA", 10.00, 300000);
        fixture.booking(900001, "ZT4001", "KSTL", "HK", 900000, 0);
        fixture.segment(900101, 900001, 1, "Z1", "Z1 412", FAR, FAR.plusHours(2), "ZTA", 800000, 100000, "HK", "9010000900101");
    }

    private static String quote(String date) {
        return "<b:QuoteReissueRq><b:Pnr>ZT4001</b:Pnr><b:SegId>900101</b:SegId><b:NewDepDate>" + date + "</b:NewDepDate></b:QuoteReissueRq>";
    }

    private static String reissue(String date, String flight) {
        return "<b:ReissueTicketRq><b:Pnr>ZT4001</b:Pnr><b:SegId>900101</b:SegId><b:NewDepDate>" + date + "</b:NewDepDate><b:FltNo>"
                + flight + "</b:FltNo></b:ReissueTicketRq>";
    }

    @Test
    void theChangeFeeComesFromTheFareRule() {
        Answer answer = soap.call(quote("2026-12-15"));
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.xpath("string(//*[local-name()='ChngFee'])")).isEqualTo("80000");
        assertThat(answer.xpath("string(//*[local-name()='ChngFee']/@cur)")).isEqualTo("INR");
        assertThat(answer.text("NewDepDate")).isEqualTo("2026-12-15");
    }

    @Test
    void platinumAccountsPayNoChangeFeeFarEnoughAhead() {
        jdbc.update("UPDATE BKG_HDR SET CORP_CD = 'MRDN' WHERE BKG_ID = 900001");
        assertThat(soap.call(quote("2026-12-15")).xpath("string(//*[local-name()='ChngFee'])")).isEqualTo("0");
    }

    @Test
    void aDateInThePastHasNoAvailability() {
        Answer answer = soap.call(quote("2026-11-20"));
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RI-401");
    }

    @Test
    void aSegmentThatIsNotLiveCannotBeChanged() {
        jdbc.update("UPDATE BKG_SEG SET SEG_STAT_CD = 'XX' WHERE SEG_ID = 900101");
        Answer answer = soap.call(quote("2026-12-15"));
        assertThat(answer.text("ErrCd")).isEqualTo("RI-401");
    }

    @Test
    void anUnknownPnrIsABusinessError() {
        Answer answer = soap.call("<b:QuoteReissueRq><b:Pnr>ZT9996</b:Pnr><b:SegId>1</b:SegId><b:NewDepDate>2026-12-15</b:NewDepDate></b:QuoteReissueRq>");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-101");
    }

    @Test
    void reissuingMovesTheSegmentAndTakesTheTicketNumberFromTheHub() {
        Answer answer = soap.call(reissue("2026-12-15", "Z1 418"));
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.text("TktNo")).isEqualTo("9019999999999");
        assertThat(answer.text("FltNo")).isEqualTo("Z1 418");
        assertThat(answer.text("DepDt")).isEqualTo("2026-12-15T10:00:00+05:30");
        verify(hub).reissue("Z1", "9010000900101", "Z1 418", LocalDate.of(2026, 12, 15));
        Map<String, Object> seg = jdbc.queryForMap("SELECT FLT_NO, DEP_DT, ARR_DT, TKT_NO FROM BKG_SEG WHERE SEG_ID = 900101");
        assertThat(seg.get("flt_no")).isEqualTo("Z1 418");
        assertThat(seg.get("dep_dt").toString()).startsWith("2026-12-15 10:00");
        assertThat(seg.get("arr_dt").toString()).startsWith("2026-12-15 12:00");
        assertThat(seg.get("tkt_no")).isEqualTo("9019999999999");
    }

    @Test
    void reissuingAnnouncesTheNewTicket() {
        soap.call(reissue("2026-12-15", "Z1 418"));
        List<Map<String, Object>> events = jdbc.queryForList("SELECT EVT_TYP, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE PNR = 'ZT4001'");
        assertThat(events).hasSize(1);
        assertThat(events.get(0).get("evt_typ")).isEqualTo("ticket.reissued");
        assertThat(events.get(0).get("payload").toString()).contains("\"ticketNo\": \"9019999999999\"").contains("\"segId\": 900101")
                .contains("2026-12-15T10:00:00+05:30");
    }

    @Test
    void theTicketNumberIsKeptWhenTheHubDoesNotReportOne() {
        when(hub.reissue(anyString(), anyString(), anyString(), any(LocalDate.class)))
                .thenReturn(new com.bakeyourtrip.supplier.HubResult("OK-77", "reissued"));
        Answer answer = soap.call(reissue("2026-12-15", "Z1 418"));
        assertThat(answer.text("TktNo")).isEqualTo("9010000900101");
    }

    @Test
    void noAvailabilityAtTheHubIsABusinessError() {
        when(hub.reissue(anyString(), anyString(), anyString(), any(LocalDate.class)))
                .thenThrow(new HubRejectedException("NO_SEATS", "flight is full"));
        Answer answer = soap.call(reissue("2026-12-15", "Z1 418"));
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RI-401");
        assertThat(jdbc.queryForObject("SELECT FLT_NO FROM BKG_SEG WHERE SEG_ID = 900101", String.class)).isEqualTo("Z1 412");
    }

    @Test
    void aHubTimeoutIsAnAirlineUnavailableError() {
        when(hub.reissue(anyString(), anyString(), anyString(), any(LocalDate.class))).thenThrow(new HubUnavailableException("timed out"));
        Answer answer = soap.call(reissue("2026-12-15", "Z1 418"));
        assertThat(answer.text("ErrCd")).isEqualTo("RF-130");
    }
}
