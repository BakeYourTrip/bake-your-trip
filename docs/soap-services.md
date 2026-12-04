# SOAP services

SOAP 1.1 over HTTP, document/literal, namespace `urn:byt:core:v1`, endpoint `http://localhost:8080/ws`. WSDLs are
at `/ws/{Service}.wsdl` (`make wsdl` prints them); the schemas are in `core/src/main/resources/xsd`. These
services predate the REST API and are what BYT's own tools and several partners still use.

## Services

| Service | Operations | Error codes |
|---|---|---|
| `RefundService` | `QuoteRefund`, `RequestRefund`, `GetRefundStatus` | `RF-101`, `RF-104`, `RF-109`, `RF-117`, `RF-120`, `RF-130` |
| `FareRuleService` | `GetFareRules` | `FR-201` |
| `CancellationService` | `CancelBooking`, `CancelSegment` | `CX-301`, `RF-130` |
| `ReissueService` | `QuoteReissue`, `ReissueTicket` | `RI-401`, `RF-130` |
| `PaymentService` | `GetPayments`, `GetRefundLedger` | `PY-501` |

Request and response elements are named `<Operation>Rq` and `<Operation>Rs`. Amounts are integer paise with
`cur="INR"`; timestamps are ISO-8601 with `+05:30`.

## Authentication

WS-Security `UsernameToken` with `PasswordText` in the SOAP header, checked against `WS_USER` (bcrypt). The
integration user is `INTG01`; its password comes from `WS_INTG01_PASSWORD` and is set at startup. Any WS user can
call every operation; there is no per-user scoping.

```xml
<soap:Header>
  <wsse:Security><wsse:UsernameToken>
    <wsse:Username>INTG01</wsse:Username>
    <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordText">...</wsse:Password>
  </wsse:UsernameToken></wsse:Security>
</soap:Header>
```

## Results and errors

Every response carries `ResultCd`: `S` success, `W` success with warnings, `E` business error, with `ErrCd` and
`ErrTxt` on `E` and `W`. **Business errors are successful HTTP responses** (status 200); callers must read
`ResultCd`. SOAP Faults appear only for malformed requests (`soap:Client`) and failed authentication
(`soap:Client`, `wsse:FailedAuthentication`), both with HTTP 500.

```xml
<b:RequestRefundRs><b:ResultCd>S</b:ResultCd><b:RfndRef>RF00048213</b:RfndRef>
  <b:ReqAmt cur="INR">862000</b:ReqAmt><b:PnltyAmt cur="INR">83000</b:PnltyAmt><b:Sts>P</b:Sts></b:RequestRefundRs>

<b:RequestRefundRs><b:ResultCd>E</b:ResultCd><b:ErrCd>RF-104</b:ErrCd>
  <b:ErrTxt>SEG 550901 NOT REFUNDABLE</b:ErrTxt></b:RequestRefundRs>
```

| Code | Meaning |
|---|---|
| `RF-101` | PNR (or refund, or segment) not found |
| `RF-104` | Segment not refundable (already refunded or flown) |
| `RF-109` | Duplicate client reference; the existing refund is returned with `W` |
| `RF-117` | Partial: some segments refused; the refused ones are listed in `ErrTxt` as free text, for example `SEG 550901 RF-104` |
| `RF-120` | Airline rejected the request |
| `RF-130` | Airline hub unavailable (also the equivalent for cancel and reissue) |
| `FR-201` | No fare rule |
| `CX-301` | Already cancelled |
| `RI-401` | No availability |
| `PY-501` | No payments (or no ledger rows) for the booking |

## Operations in brief

- **`QuoteRefund(Pnr, SegIds?)`** computes the refund per segment without creating anything. The penalty is a
  percentage of the segment's base fare (rounded down to whole rupees), capped per segment; taxes are refunded in
  full; the convenience fee is never refunded. Platinum-tier companies pay no penalty when the request is made at
  least 72 hours before departure (India time).
- **`RequestRefund(Pnr, SegIds, RsnCd, ReqBy, ClntRef?)`** creates a refund request (status `P`, or `A` when the
  amount is at most `REFUND_AUTO_APPROVE_PAISE`) and asks the airline hub for the refund. With `ClntRef`, a
  second call for the same PNR within 24 hours returns the first request with `W` / `RF-109`.
- **`GetFareRules(Pnr | CarrCd + FareBasis)`** returns the published fare-rule text and the percentage and cap
  used for the calculation. The published text states the rule per booking; quotes are computed per segment, so
  the two can differ.
- **`CancelBooking`, `CancelSegment`** call the hub, set segment and booking statuses to `XX` and emit
  `booking.updated`.
- **`QuoteReissue`, `ReissueTicket`** price and perform a date or flight change using the fare rules and the hub,
  and emit `ticket.reissued`.
- **`GetPayments`, `GetRefundLedger`** return the booking's payment transactions and refund ledger rows.

## Load behaviour

SOAP requests run on a dedicated worker pool (`SOAP_POOL_SIZE` threads, queue `SOAP_QUEUE_CAPACITY`), so a slow
airline hub delays calls queued behind it; when the queue is full the endpoint answers HTTP 503 with an HTML
maintenance page rather than a SOAP Fault. Calls that reach the hub wait up to 15 seconds and then return
`ResultCd E` with `RF-130`.
