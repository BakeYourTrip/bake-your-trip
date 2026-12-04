# Changelog

## 6.4.2 (2026-11-18)
- Reporting copies refresh concurrently; the refresh log now records every run.
- Webhook dispatcher records every delivery attempt, including timeouts.
- Fix: refund quotes listed segments out of order for multi-segment bookings.

## 6.4.0 (2026-09-02)
- Airline hub integration replaces the per-airline connectors.
- `flight.disrupted` webhook event.
- Ask-BYT can forward questions to an external assistant (`ASK_BYT_MODE`).

## 6.3.0 (2026-03-10)
- Keycloak 26 realm; REST roles read from `realm_access.roles`.
- `ops_readonly` role and the `rpt` schema for operations reporting.

## 6.2.1 (2025-11-21)
- Corporate account code cross-reference (`ORG_XREF`) with effective dates.

## 6.2.0 (2025-08-05)
- Refund ledger postings by a scheduled job (`refund-posting`).
- Automatic approval of refunds up to `REFUND_AUTO_APPROVE_PAISE`.

## 6.0.0 (2024-04-16)
- Java 21, Spring Boot 3.
- REST API `v2`; `v1` retired except for Ask-BYT.

## 5.3.0 (2023-01-30)
- Reissue service (`QuoteReissue`, `ReissueTicket`).

## 5.0.0 (2021-06-14)
- REST API `v1` for web and partner use; SOAP services unchanged.

## 4.1.0 (2019-03-25)
- Cancellation service and fare rule service.

## 3.1.0 (2017-02-06)
- Payment service (`GetPayments`).

## 3.0.0 (2016-05-23)
- First SOAP release: refund quote and request.
