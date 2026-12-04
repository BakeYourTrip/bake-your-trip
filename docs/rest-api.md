# REST API

Base path `/api/v2` (`http://localhost:8080/api/v2` in development), JSON, UTF-8. The generated contract is
`openapi/openapi.yaml` (`make openapi`); this page describes behaviour.

- [Authentication](#authentication)
- [Conventions](#conventions)
- [Who sees what](#who-sees-what)
- [Bookings](#bookings) · [Travellers](#travellers) · [Trips](#trips) · [Refunds](#refunds)
- [Notifications](#notifications) · [Webhook subscriptions](#webhook-subscriptions)
- [Parameters](#parameters) · [Ask-BYT](#ask-byt)

## Authentication

Every request needs a Keycloak access token: `Authorization: Bearer <token>`. Tokens are RS256, issued by realm
`byt`, must carry the audience `byt-api`, and live five minutes (refresh tokens thirty). Both
`http://keycloak:8180/realms/byt` and `http://localhost:8180/realms/byt` are accepted as the issuer, so tokens
obtained from either address work.

Tokens for scripts:

```sh
# integration access (service account of byt-integration)
curl -s -d grant_type=client_credentials -d client_id=byt-integration -d client_secret=byt-integration-dev \
  http://localhost:8180/realms/byt/protocol/openid-connect/token

# a user's token (client byt-cli)
curl -s -d grant_type=password -d client_id=byt-cli -d username=agent@bakeyourtrip.example -d password=changeme \
  http://localhost:8180/realms/byt/protocol/openid-connect/token
```

Claims the service reads: `sub`, `preferred_username`, `email`, `realm_access.roles`, and `corp_cd` for company
users. Roles: `traveller`, `travel_admin`, `support_agent`, `support_supervisor`, `finance_approver`,
`ops_analyst`, `integration`.

A missing, expired or invalid token is answered with 401.

## Conventions

- **Money** is a decimal string in rupees with two decimals: `"12345.50"`.
- **Times** are ISO-8601 with the India offset: `2026-12-04T07:10:00+05:30`. Date parameters are `YYYY-MM-DD`.
- **Lists** take `page` (0-based, default 0) and `size` (default 20, maximum 100) and return
  `{"items": [...], "page": 0, "size": 20, "total": 133}`. A `size` outside 1 to 100 or a negative `page` is a
  400 (`invalid_paging`).
- **Errors** are `application/problem+json`:

  ```json
  {"type": "urn:byt:problem:not_found", "title": "Not Found", "status": 404,
   "detail": "Booking K7Q2ZP not found", "code": "not_found"}
  ```

  Statuses used: 400 (bad input), 401 (no valid token), 403 (authenticated but the role may not use the
  endpoint), 404 (not found, or outside the caller's scope), 409 (state conflict), 500.
- **Request id.** Every response carries `X-Request-Id`; a value sent by the caller is kept. A W3C `traceparent`
  header is honoured.
- **Soft deletes.** Rows flagged deleted in the database never appear in REST responses.

## Who sees what

| Caller | Sees |
|---|---|
| `integration` (service account), `support_agent`, `support_supervisor`, `finance_approver` | Everything ("staff" below) |
| `travel_admin` | Bookings and travellers of the company in their `corp_cd` claim |
| `traveller` | Their own bookings and profile; the traveller is matched by the token `sub` against the Keycloak id stored on the traveller record |
| Any other role (for example `ops_analyst`) | Nothing: empty lists, 404 on single items |

A request for something outside the caller's scope returns 404, never 403, so the existence of a booking is not
revealed. A `travel_admin` who passes another company's `corpCd` to the booking list also gets 404. 403 is
returned only when a role is not allowed to use an endpoint at all (parameters, webhooks, refund decisions).

| Endpoint group | Roles |
|---|---|
| Bookings, travellers, trips | See the scoping above |
| `GET /refunds` | Staff |
| `POST /refunds/{ref}/approve`, `.../reject` | `finance_approver`, `support_supervisor` |
| `/notifications`, `/notifications/outbox` | `integration`, `support_agent`, `support_supervisor`, `finance_approver` |
| `/webhooks/subscriptions` | `integration` |
| `/admin/params` | `support_supervisor` |
| `/api/v1/askbyt` | Any signed-in user |

## Bookings

### `GET /bookings`

Filters (all optional): `corpCd`, `paxId`, `status` (`HK`, `TK`, `XX`, `UN`, `RF`), `fromDate`, `toDate`
(inclusive, applied to the creation date), plus `page` and `size`. An unknown status or `fromDate` after
`toDate` is a 400. Items are full bookings, segments included.

### `GET /bookings/{pnr}`

```json
{
  "pnr": "K7Q2ZP", "corpCd": "MRDN", "paxId": 100231, "status": "HK", "statusText": "Confirmed",
  "channel": "CORP", "totalAmount": "18450.00", "convenienceFee": "350.00",
  "createdAt": "2026-11-02T10:14:05+05:30",
  "segments": [
    {"segId": 550901, "segNo": 1, "carrier": "Z1", "flightNo": "Z1 412", "from": "DEL", "to": "BOM",
     "departure": "2026-12-04T07:10:00+05:30", "arrival": "2026-12-04T09:20:00+05:30",
     "fareBasis": "YFLX", "cabin": "Y", "baseFare": "8200.00", "tax": "1250.00", "status": "HK",
     "ticketNo": "9012345678901"}
  ]
}
```

`corpCd` is `null` for consumer bookings. `channel` is `WEB`, `APP`, `CORP` or `AGT`. `totalAmount` includes
the convenience fee. Status codes: `HK` confirmed, `TK` schedule change accepted, `XX` cancelled, `UN` unable
(airline cancelled), `RF` refunded; `statusText` is the readable form.

## Travellers

### `GET /travellers/{paxId}`
### `GET /travellers?email=`

```json
{"paxId": 100001, "firstName": "Rhea", "lastName": "Menon", "email": "traveller@meridianbank.example",
 "mobile": "9810010001", "corpCd": "MRDN"}
```

The e-mail lookup is case-insensitive and returns one traveller. `corpCd` comes from the cross-reference
(`ORG_XREF`) row that is effective today, and is `null` for consumers or when the company code is no longer
effective. Scope: staff see everyone; a `travel_admin` sees their company's travellers; a `traveller` sees
themselves. A missing `email` is a 400, no match is a 404.

## Trips

### `GET /trips/{pnr}`

A booking's journey with live flight status and the latest refund against each segment.

```json
{
  "pnr": "K7Q2ZP", "corpCd": "MRDN", "status": "HK", "statusText": "Confirmed",
  "segments": [
    {"segId": 550901, "segNo": 1, "carrier": "Z1", "flightNo": "Z1 412", "from": "DEL", "to": "BOM",
     "departure": "2026-12-04T07:10:00+05:30", "arrival": "2026-12-04T09:20:00+05:30",
     "cabin": "Y", "status": "HK",
     "flightStatus": {"statusCd": "DLY", "delayMin": 45, "updatedAt": "2026-12-04T05:40:00+05:30"},
     "latestRefund": {"rfndRef": "RF00048213", "status": "P", "amount": "8620.00",
                      "requestedAt": "2026-12-01T10:15:00+05:30"}}
  ]
}
```

`flightStatus` and `latestRefund` are `null` when there is none. Flight status codes: `ONT` on time, `DLY`
delayed, `CNX` cancelled, `DIV` diverted. Refund status codes: `P` pending approval, `A` approved, `R` rejected,
`D` disbursed, `X` withdrawn.

## Refunds

Requests are created through SOAP (`RefundService`). REST exposes the approval queue that finance works from.

### `GET /refunds`

Filter `status` (`P`, `A`, `R`, `D`, `X`; default all), plus `page` and `size`. Newest first.

```json
{"items": [
  {"rfndRef": "RF00048201", "pnr": "R9T5NB", "corpCd": "CRST", "segIds": [550904],
   "requestedAmount": "24700.00", "penaltyAmount": "1100.00", "status": "P", "statusText": "Pending approval",
   "reason": "VOL", "requestedBy": "desk", "requestedAt": "2026-11-29T10:15:00+05:30"}
 ], "page": 0, "size": 20, "total": 1}
```

Reason codes: `VOL` voluntary, `INV` involuntary, `SCH` schedule change, `MED` medical, `DUP` duplicate.

### `POST /refunds/{rfndRef}/approve`
### `POST /refunds/{rfndRef}/reject`

No request body. Moves a refund in status `P` to `A` or `R`, records the caller as approver and the time, emits a
`refund.status_changed` webhook event and returns the updated refund (same shape as above). A refund that is no
longer pending answers 409 (`refund_not_pending`); an unknown reference answers 404. Approved refunds are posted
to the ledger by the `refund-posting` job at least thirty minutes later.

## Notifications

### `POST /notifications`

```json
{"channel": "email", "to": "traveller@meridianbank.example", "template": "FLIGHT_DELAY", "params": {"pnr": "K7Q2ZP"}}
```

`channel` is `email`, `sms` or `whatsapp`; `to` is at most 120 characters, `template` at most 30. The message is
written to the outbox with status `Q` (queued for the mail and SMS gateway) and the call returns 201:

```json
{"id": 4021, "channel": "email", "to": "traveller@meridianbank.example", "template": "FLIGHT_DELAY",
 "params": {"pnr": "K7Q2ZP"}, "status": "Q", "createdAt": "2026-12-01T09:30:12+05:30"}
```

### `GET /notifications/outbox`

Optional `channel`, `page`, `size`. Newest first, same item shape.

## Webhook subscriptions

Integration role only. Delivery semantics and payloads are in `webhooks.md`.

### `POST /webhooks/subscriptions`

```json
{"url": "http://desk:8000/hooks/byt", "events": ["flight.disrupted", "refund.status_changed"], "secret": "optional"}
```

`url` must be an absolute http(s) address and `events` must be a non-empty list from `booking.updated`,
`flight.disrupted`, `refund.status_changed`, `ticket.reissued`. If `secret` is omitted one is generated. The
response (201) includes the secret; it is shown only here:

```json
{"id": "sub_7K2M9Q4T1XWB", "url": "http://desk:8000/hooks/byt", "events": ["flight.disrupted", "refund.status_changed"],
 "owner": "service-account-byt-integration", "active": true, "createdAt": "2026-12-01T09:30:12+05:30",
 "secret": "9f2c...e1"}
```

### `GET /webhooks/subscriptions`

Active subscriptions, paged, without secrets.

### `DELETE /webhooks/subscriptions/{id}`

Deactivates the subscription (204). Its delivery history is kept; an unknown or already inactive id is a 404.

### `GET /webhooks/subscriptions/{id}/deliveries`

Delivery attempts, newest first, paged:
`{id, eventId, eventType, attempt, httpStatus, durationMs, status, nextTry, createdAt}`. Status `D` delivered,
`R` failed and waiting for a retry (`nextTry` set), `F` failed with nothing pending.

## Parameters

`support_supervisor` only.

### `GET /admin/params`

```json
[{"name": "ASK_BYT_MODE", "value": "legacy", "updatedBy": "supervisor@bakeyourtrip.example",
  "updatedAt": "2026-11-20T11:02:44+05:30"}]
```

### `PUT /admin/params/{name}`

```json
{"value": "desk"}
```

Only existing parameters can be changed (404 otherwise). Validation (400 `invalid_value`): `ASK_BYT_MODE` must be
`legacy`, `shadow` or `desk`; `ASK_BYT_DESK_TIMEOUT_MS` a positive number; `ASK_BYT_DESK_URL` empty or an http(s)
URL. Returns the updated parameter. Changes apply to the next question asked.

## Ask-BYT

`POST /api/v1/askbyt` (note `v1`; this is the only `v1` endpoint). Any signed-in user.

```json
{"question": "My flight got cancelled, can I get my money back?", "sessionId": "s-81f2", "pnr": "K7Q2ZP"}
```

`sessionId` and `pnr` are optional; `question` is required, at most 1000 characters. Response:

```json
{"answer": "...", "source": "legacy", "matchedId": 12}
```

| Mode (`ASK_BYT_MODE`) | Behaviour |
|---|---|
| `legacy` (default) | The question is lower-cased and keyword hits are counted against `FAQ_KB.KEYWORDS` (comma separated). The best entry is returned if it has at least two hits (`source: "legacy"`, `matchedId` set); otherwise "Sorry, I can't help with that. Please contact BYT care." (`matchedId: null`). The bot cannot read bookings or act on them. |
| `shadow` | Answers from the legacy bot. A copy of the question goes to the Desk in the background and both answers are logged. |
| `desk` | Forwards to `{ASK_BYT_DESK_URL}/ask` with the caller's own bearer token and returns the Desk's answer (`source: "desk"`, `matchedId: null`). On any error, non-200 answer or timeout (`ASK_BYT_DESK_TIMEOUT_MS`, default 8000) it returns the legacy answer with `source: "fallback"`. |

The forwarded request is `{"question", "sessionId", "pnr", "channel": "web"}` with `Authorization: Bearer <the
caller's token>`. The Desk is expected to answer `200 {"answer": "...", "actions": [...], "handoff": false}`;
`answer` is used.
