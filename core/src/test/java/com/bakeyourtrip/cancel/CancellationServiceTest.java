package com.bakeyourtrip.cancel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.supplier.HubRejectedException;
import com.bakeyourtrip.supplier.HubUnavailableException;
import com.bakeyourtrip.testsupport.AbstractSoapTest;
import com.bakeyourtrip.testsupport.SoapClient.Answer;

class CancellationServiceTest extends AbstractSoapTest {

    private static final LocalDateTime FAR = LocalDateTime.of(2026, 12, 10, 10, 0);

    private void twoSegments(String pnr, long id) {
        fixture.booking(id, pnr, "KSTL", "HK", 2000000, 0);
        fixture.segment(id + 100, id, 1, "Z1", "Z1 412", FAR, FAR.plusHours(2), "ZTA", 800000, 100000, "HK", String.format("901%010d", id + 100));
        fixture.segment(id + 101, id, 2, "Z1", "Z1 413", FAR.plusDays(4), FAR.plusDays(4).plusHours(2), "ZTA", 800000, 100000, "HK",
                String.format("901%010d", id + 101));
    }

    private String bookingStatus(long id) {
        return jdbc.queryForObject("SELECT BKG_STAT_CD FROM BKG_HDR WHERE BKG_ID = ?", String.class, id).trim();
    }

    private String segmentStatus(long segId) {
        return jdbc.queryForObject("SELECT SEG_STAT_CD FROM BKG_SEG WHERE SEG_ID = ?", String.class, segId).trim();
    }

    @Test
    void cancellingABookingCancelsEverySegmentAtTheHub() {
        twoSegments("ZT3001", 900001);
        Answer answer = soap.call("<b:CancelBookingRq><b:Pnr>ZT3001</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.text("BkgStat")).isEqualTo("XX");
        assertThat(bookingStatus(900001)).isEqualTo("XX");
        assertThat(segmentStatus(900101)).isEqualTo("XX");
        assertThat(segmentStatus(900102)).isEqualTo("XX");
        verify(hub).cancel("Z1", String.format("901%010d", 900101), "900101");
        verify(hub).cancel("Z1", String.format("901%010d", 900102), "900102");
    }

    @Test
    void cancellingABookingTwiceIsABusinessError() {
        twoSegments("ZT3002", 900002);
        soap.call("<b:CancelBookingRq><b:Pnr>ZT3002</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>");
        Answer again = soap.call("<b:CancelBookingRq><b:Pnr>ZT3002</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>");
        assertThat(again.status()).isEqualTo(200);
        assertThat(again.text("ResultCd")).isEqualTo("E");
        assertThat(again.text("ErrCd")).isEqualTo("CX-301");
    }

    @Test
    void cancellingOneSegmentLeavesTheBookingOpen() {
        twoSegments("ZT3003", 900003);
        Answer answer = soap.call("<b:CancelSegmentRq><b:Pnr>ZT3003</b:Pnr><b:SegId>900103</b:SegId><b:RsnCd>SCH</b:RsnCd></b:CancelSegmentRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("S");
        assertThat(answer.text("BkgStat")).isEqualTo("HK");
        assertThat(segmentStatus(900103)).isEqualTo("XX");
        assertThat(segmentStatus(900104)).isEqualTo("HK");
        assertThat(bookingStatus(900003)).isEqualTo("HK");
        verify(hub, never()).cancel(anyString(), eq(String.format("901%010d", 900104)), anyString());
    }

    @Test
    void cancellingTheLastLiveSegmentClosesTheBooking() {
        twoSegments("ZT3004", 900004);
        soap.call("<b:CancelSegmentRq><b:Pnr>ZT3004</b:Pnr><b:SegId>900104</b:SegId><b:RsnCd>VOL</b:RsnCd></b:CancelSegmentRq>");
        Answer last = soap.call("<b:CancelSegmentRq><b:Pnr>ZT3004</b:Pnr><b:SegId>900105</b:SegId><b:RsnCd>VOL</b:RsnCd></b:CancelSegmentRq>");
        assertThat(last.text("BkgStat")).isEqualTo("XX");
        assertThat(bookingStatus(900004)).isEqualTo("XX");
    }

    @Test
    void anAlreadyCancelledSegmentIsABusinessError() {
        twoSegments("ZT3005", 900005);
        jdbc.update("UPDATE BKG_SEG SET SEG_STAT_CD = 'XX' WHERE SEG_ID = 900105");
        Answer answer = soap.call("<b:CancelSegmentRq><b:Pnr>ZT3005</b:Pnr><b:SegId>900105</b:SegId><b:RsnCd>VOL</b:RsnCd></b:CancelSegmentRq>");
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("CX-301");
    }

    @Test
    void unknownPnrAndSegmentAreBusinessErrors() {
        twoSegments("ZT3006", 900006);
        assertThat(soap.call("<b:CancelBookingRq><b:Pnr>ZT9997</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>").text("ErrCd"))
                .isEqualTo("RF-101");
        Answer segment = soap.call("<b:CancelSegmentRq><b:Pnr>ZT3006</b:Pnr><b:SegId>1</b:SegId><b:RsnCd>VOL</b:RsnCd></b:CancelSegmentRq>");
        assertThat(segment.status()).isEqualTo(200);
        assertThat(segment.text("ErrCd")).isEqualTo("RF-101");
    }

    @Test
    void aHubTimeoutLeavesTheBookingUntouched() {
        twoSegments("ZT3007", 900007);
        when(hub.cancel(anyString(), anyString(), anyString())).thenThrow(new HubUnavailableException("timed out"));
        Answer answer = soap.call("<b:CancelBookingRq><b:Pnr>ZT3007</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>");
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.text("ResultCd")).isEqualTo("E");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-130");
        assertThat(bookingStatus(900007)).isEqualTo("HK");
        assertThat(segmentStatus(900107)).isEqualTo("HK");
    }

    @Test
    void aHubRejectionIsReportedAsAirlineRejected() {
        twoSegments("ZT3008", 900008);
        when(hub.cancel(anyString(), anyString(), anyString())).thenThrow(new HubRejectedException("NOT_CANCELLABLE", "already flown"));
        Answer answer = soap.call("<b:CancelSegmentRq><b:Pnr>ZT3008</b:Pnr><b:SegId>900108</b:SegId><b:RsnCd>VOL</b:RsnCd></b:CancelSegmentRq>");
        assertThat(answer.text("ErrCd")).isEqualTo("RF-120");
    }

    @Test
    void aCancellationAnnouncesTheBookingUpdate() {
        twoSegments("ZT3009", 900009);
        soap.call("<b:CancelBookingRq><b:Pnr>ZT3009</b:Pnr><b:RsnCd>VOL</b:RsnCd></b:CancelBookingRq>");
        List<Map<String, Object>> events = jdbc.queryForList("SELECT EVT_TYP, PAYLOAD::text AS payload FROM WEBHOOK_EVT WHERE PNR = 'ZT3009'");
        assertThat(events).hasSize(1);
        assertThat(events.get(0).get("evt_typ")).isEqualTo("booking.updated");
        assertThat(events.get(0).get("payload").toString()).contains("\"status\": \"XX\"").contains("\"segId\": 900109");
    }
}
