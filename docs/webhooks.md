# Webhooks

BYT pushes business events to HTTP endpoints that integrations register. Delivery is at-least-once: your
receiver must tolerate duplicates and events out of order.

## Subscribing

`POST /api/v2/webhooks/subscriptions` with an `integration` token (see `rest-api.md`):

```json
{"url": "http://desk:8000/hooks/byt", "events": ["flight.disrupted", "refund.status_changed"], "secret": "optional"}
```

If `secret` is omitted BYT generates one and returns it once in the response. Every active subscription that lists
an event's type receives that event. `GET /webhooks/subscriptions/{id}/deliveries` shows every attempt.

## Events

| Type | Emitted when | `data` |
|---|---|---|
| `booking.updated` | A booking or segment status changes (cancellation, airline disruption) | `{status, segments: [{segId, status}]}` |
| `flight.disrupted` | A flight a booking depends on is delayed, diverted or cancelled | `{carrier, flightNo, depDate, statusCd, delayMin, segIds}`; `statusCd` is `DLY`, `CNX` or `DIV` |
| `refund.status_changed` | A refund is requested, approved, rejected or disbursed | `{refundRef, status, amount}` |
| `ticket.reissued` | A ticket is reissued | `{segId, ticketNo, departure}` |

`amount` is a rupee string. `flight.disrupted` is sent once per affected booking.

## Delivery

```http
POST /hooks/byt
Content-Type: application/json
X-BYT-Event-Id: evt_01JD8Y2W6Q3K
X-BYT-Event-Type: flight.disrupted
X-BYT-Signature: t=1764482400,v1=5d41402abc4b2a76b9719d911017c592...

{"id":"evt_01JD8Y2W6Q3K","type":"flight.disrupted","occurredAt":"2026-12-04T05:40:00+05:30","corpCd":"MRDN","pnr":"K7Q2ZP",
 "data":{"carrier":"Z1","flightNo":"Z1 412","depDate":"2026-12-04","statusCd":"CNX","delayMin":0,"segIds":[550901]}}
```

`corpCd` is `null` for consumer bookings. The body is the exact bytes that were signed; do not re-serialise it
before verifying.

## Verifying the signature

`X-BYT-Signature` is `t=<unix seconds>,v1=<hex>`, where `v1 = hex(HMAC_SHA256(secret, "<t>." + raw_body))` with the
subscription secret. Reject a request whose signature does not match or whose `t` is more than five minutes old.

```python
import hashlib, hmac, time

def verify(secret: str, header: str, raw_body: bytes, tolerance: int = 300) -> bool:
    parts = dict(p.split("=", 1) for p in header.split(","))
    t, v1 = parts.get("t"), parts.get("v1")
    if not t or not v1 or abs(time.time() - int(t)) > tolerance:
        return False
    expected = hmac.new(secret.encode(), f"{t}.".encode() + raw_body, hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected, v1)
```

## Responding, retries and failure

- Answer with any 2xx **within 2 seconds** and process the event asynchronously. An answer that arrives later
  counts as a timeout, even if it was a 2xx, and the event is sent again.
- A failed attempt (non-2xx, timeout, connection error) is retried after 10 seconds, 1 minute, 5 minutes and 30
  minutes. After the last retry the delivery is marked failed and is not attempted again: five attempts at most.
- Retries survive a restart of BYT; events that were never delivered in the last 24 hours are re-queued at
  startup.

## What to expect

- **Duplicates.** The same event can arrive more than once (same `id` and `X-BYT-Event-Id`): a first attempt can
  be sent twice a few hundred milliseconds apart, and slow receivers see retries. Deduplicate on the event id.
- **No ordering.** Events are taken from a shared queue by several workers. A `refund.status_changed` can arrive
  before the `booking.updated` that came before it. Use `occurredAt` and the current state in BYT, not arrival
  order.
- **No rate limit.** A burst of airline events is forwarded as fast as the workers can send. Receivers should
  queue and acknowledge quickly.

## Delivery log

Every attempt is stored (status `D` delivered, `R` failed and waiting for a retry, `F` failed with nothing
pending) and is available through the deliveries endpoint above.
