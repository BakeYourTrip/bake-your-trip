# Architecture

BakeYourTrip (BYT) sells flights to consumers and to companies. One Java service, `byt-core`, holds the business
logic; everything else is a collaborator around it.

```text
 Browser: byt-web (React, nginx :3000) --- OIDC (PKCE) ---> Keycloak (:8180, realm byt)
        | /api/v2 (JWT)   /api/v1/askbyt
        v
 +-------------------------------------------------------------+        +----------------------+
 | byt-core :8080  (Java 21, Spring Boot 3)                    |  HTTP  | Airline hub          |
 |  REST /api/v2 (JWT)      SOAP /ws (WS-Security)             |<------>| (development: the    |
 |  webhook dispatcher      Ask-BYT      scheduled jobs        |  events|  WireMock stub)      |
 +---------------------------+---------------------------------+        +----------------------+
                             | JDBC
                             v
                 Postgres 16, database byt
                   schema core   (application tables)
                   schema rpt    (reporting copies, read-only role ops_readonly)
 Outbound: webhooks to subscribers (HMAC signed); mail and SMS gateway (development: the outbox table)
```

## Components

| Component | Role |
|---|---|
| `byt-core` | REST (`/api/v2`), SOAP (`/ws`), webhook dispatcher, Ask-BYT, scheduled jobs, airline event intake |
| `byt-web` | The web app. nginx serves the build and proxies `/api` to `byt-core` |
| Keycloak 26 | Identity for REST and the web app (realm `byt`, imported from `keycloak/realm-byt.json`) |
| Postgres 16 | One database, `byt`. Schema `core` is owned by `byt_app`; schema `rpt` holds read-only copies |
| Airline hub | One endpoint standing for all airlines: flight status, cancellations, refunds, reissues; pushes flight events |

## The service

`core/src/main/java/com/bakeyourtrip` is organised by capability, and the packages come from different
generations of the codebase:

| Package | Surface | Notes |
|---|---|---|
| `booking`, `traveller`, `trip`, `notify` | REST | `*Service`, `*Repository`, records |
| `admin`, `askbyt` | REST | Parameters; the help bot and its Desk forwarding |
| `refund` | SOAP and REST | `*Svc`, `*Dao`, `*Vo` classes behind `RefundService`; the approval queue controller sits beside them |
| `farerule`, `cancel`, `reissue`, `payment` | SOAP | Endpoints generated from XSDs in `core/src/main/resources/xsd` |
| `webhook` | REST and background | Subscriptions API, event publisher, dispatcher |
| `supplier` | Outbound and inbound | Airline hub client, `POST /internal/airline-events` |
| `jobs`, `reporting` | Background | `refund-posting`, `flight-status-poll`, `rpt-refresh` |
| `security`, `common` | Shared | Token validation, scoping, errors, money and time helpers |

Data access is `JdbcTemplate`; there is no ORM. Migrations are Flyway files in `db/migrations`, run by the
service on start.

## Cross-cutting rules

- **Money.** Stored as integer paise (`BIGINT`), INR. REST and webhooks show decimal rupees as strings with two
  decimals. SOAP carries paise with `cur="INR"`.
- **Time.** The database holds India local time (Asia/Kolkata) in `TIMESTAMP` columns without a zone. REST, SOAP
  and webhooks use ISO-8601 with the `+05:30` offset. `BYT_CLOCK_DATE` fixes "today" for repeatable runs.
- **Identifiers.** PNR: six upper-case letters and digits. Refund reference: `RF` and eight digits.
- **Authentication.** REST: Keycloak access tokens, audience `byt-api`. SOAP: WS-Security user token checked
  against `WS_USER`. Airline events: HMAC signature. Webhooks out: HMAC signature per subscription.
- **Scoping.** Callers only see what their role allows; anything else is a 404 (see `rest-api.md`).
- **Domain events.** Business changes publish events through `EventPublisher`. Each event is stored in
  `WEBHOOK_EVT` in the same transaction as the change; after commit the dispatcher picks it up.

## Request paths

- **Traveller opens a trip.** Browser, nginx `/api/v2/trips/{pnr}`, JWT validation, `Scope` predicate on the
  booking, flight status and latest refund per segment from `FLT_STAT` and `RFND_REQ`.
- **Support requests a refund over SOAP.** `/ws` request, worker pool, WS-Security check, penalty per segment,
  `RFND_REQ` row, synchronous call to the hub, `refund.status_changed` event.
- **Airline cancels a flight.** Hub posts to `/internal/airline-events`, signature checked, `FLT_STAT` updated,
  affected segments set to `UN`, `flight.disrupted` and `booking.updated` events, webhooks delivered.
- **Finance approves a refund.** `POST /api/v2/refunds/{ref}/approve`, status `A`; thirty minutes later
  `refund-posting` writes the ledger credit, sets status `D` and emits `refund.status_changed`.

## Reporting

`V7` creates schema `rpt` with one materialized view per business table. The job `rpt-refresh` refreshes them
concurrently, so operations queries see data up to five minutes old (`rpt.RPT_REFRESH_LOG`). The login role
`ops_readonly` can read `rpt` and nothing else; see `operations.md`.

## Concurrency

- SOAP calls run on a dedicated pool (`SOAP_POOL_SIZE` threads, queue `SOAP_QUEUE_CAPACITY`). Time in the queue
  adds to latency; a full queue answers HTTP 503 with an HTML page. REST uses the normal web pool and is not
  affected.
- Calls to the airline hub from the SOAP side are synchronous with a 15-second timeout.
- Webhook delivery uses `WEBHOOK_WORKERS` threads on one shared queue.
