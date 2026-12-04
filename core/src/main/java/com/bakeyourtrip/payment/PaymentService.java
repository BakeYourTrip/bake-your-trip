package com.bakeyourtrip.payment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.bakeyourtrip.refund.BkgDao;
import com.bakeyourtrip.refund.BkgVo;
import com.bakeyourtrip.ws.Soap;
import com.bakeyourtrip.ws.gen.GetPaymentsRq;
import com.bakeyourtrip.ws.gen.GetPaymentsRs;
import com.bakeyourtrip.ws.gen.GetRefundLedgerRq;
import com.bakeyourtrip.ws.gen.GetRefundLedgerRs;
import com.bakeyourtrip.ws.gen.PyLedgerRow;
import com.bakeyourtrip.ws.gen.PyPayment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final BkgDao bkgDao;
    private final JdbcTemplate jdbc;

    public PaymentService(BkgDao bkgDao, JdbcTemplate jdbc) {
        this.bkgDao = bkgDao;
        this.jdbc = jdbc;
    }

    public GetPaymentsRs getPayments(GetPaymentsRq rq) {
        GetPaymentsRs rs = new GetPaymentsRs();
        Optional<BkgVo> booking = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (booking.isEmpty()) {
            return error(rs, Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        List<PyPayment> rows = jdbc.query("SELECT TXN_ID, PG_CD, AMT, TXN_STS, TXN_DT FROM PYMT_TXN WHERE BKG_ID = ? ORDER BY TXN_DT, TXN_ID",
                (r, i) -> {
                    PyPayment p = new PyPayment();
                    p.setTxnId(r.getLong(1));
                    p.setPgCd(r.getString(2));
                    p.setAmt(Soap.paymentPaise(r.getLong(3)));
                    p.setTxnSts(r.getString(4).trim());
                    p.setTxnDt(Soap.dateTime(r.getObject(5, LocalDateTime.class)));
                    return p;
                }, booking.get().bkgId());
        if (rows.isEmpty()) {
            return error(rs, Soap.NO_PAYMENTS, "NO PAYMENTS");
        }
        rs.setResultCd(Soap.OK);
        rs.getPayment().addAll(rows);
        return rs;
    }

    public GetRefundLedgerRs getRefundLedger(GetRefundLedgerRq rq) {
        GetRefundLedgerRs rs = new GetRefundLedgerRs();
        Optional<BkgVo> booking = bkgDao.findByPnr(Soap.pnr(rq.getPnr()));
        if (booking.isEmpty()) {
            return error(rs, Soap.PNR_NOT_FOUND, "PNR NOT FOUND");
        }
        List<PyLedgerRow> rows = jdbc.query("SELECT LDGR_ID, RFND_REF, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF FROM RFND_LDGR "
                + "WHERE BKG_ID = ? ORDER BY LDGR_ID", (r, i) -> {
                    PyLedgerRow row = new PyLedgerRow();
                    row.setLdgrId(r.getLong(1));
                    row.setRfndRef(r.getString(2).trim());
                    row.setTxnTyp(r.getString(3).trim());
                    row.setCrAmt(Soap.paymentPaise(r.getLong(4)));
                    row.setPostSts(r.getString(5).trim());
                    row.setPostDt(Soap.dateTime(r.getObject(6, LocalDateTime.class)));
                    row.setPgRef(r.getString(7));
                    return row;
                }, booking.get().bkgId());
        if (rows.isEmpty()) {
            return error(rs, Soap.NO_PAYMENTS, "NO LEDGER ROWS");
        }
        rs.setResultCd(Soap.OK);
        rs.getLedger().addAll(rows);
        return rs;
    }

    private static GetPaymentsRs error(GetPaymentsRs rs, String code, String text) {
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }

    private static GetRefundLedgerRs error(GetRefundLedgerRs rs, String code, String text) {
        rs.setResultCd(Soap.ERR);
        rs.setErrCd(code);
        rs.setErrTxt(text);
        return rs;
    }
}
