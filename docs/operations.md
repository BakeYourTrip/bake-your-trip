# Operations

## Compose

`compose.yml` defines the stack; `make up` starts it with the `dev-stubs` profile, `make down` removes it.

| Service | Host port | `mem_limit` | Notes |
|---|---|---|---|
| `byt-core` | 8080 | 768m | Runs Flyway V1 to V7 on start; healthy when `/actuator/health/readiness` is up |
| `byt-web` | 3000 | 64m | nginx; proxies `/api/` to `byt-core:8080` |
| `keycloak` | 8180 | 512m | `start-dev --import-realm`; realm from `keycloak/realm-byt.json` |
| `postgres` | 5432 | 512m | `db/init/01-init.sh` creates the database `byt` and the roles `byt_app` and `ops_readonly` on first start |
| `airline-hub-stub` (profile `dev-stubs`) | 8090 | 128m | WireMock with the mappings in `stubs/airline-hub` |

Profiles: default (`postgres`, `keycloak`, `byt-core`, `byt-web`) and `dev-stubs`. All services have health
checks, and `byt-core` waits for healthy `postgres` and `keycloak`. Compose files can be layered with `-f` to
point `AIRLINE_HUB_URL` at another hub.

Useful commands:

```sh
make up        # build and start (default profile plus dev-stubs)
make seed      # development data, once, on a database with only the migrations
make logs SVC=byt-core
make psql      # psql as byt_app
make test      # Maven and web tests
make openapi   # regenerates openapi/openapi.yaml from the running service
make wsdl      # prints the WSDL URLs
```

`make down` removes containers but keeps the `pgdata` volume. Use `docker compose --profile '*' down -v` to drop
the database as well.

## Configuration

All configuration is environment variables; `.env.example` has the development values.

| Variable | Default | Purpose |
|---|---|---|
| `BYT_DB_URL`, `BYT_DB_USER`, `BYT_DB_PASSWORD` | `jdbc:postgresql://postgres:5432/byt`, `byt_app`, `byt_app` | Application database |
| `POSTGRES_PASSWORD` | `postgres` | Postgres superuser (used by the init script only) |
| `OPS_READONLY_PASSWORD` | `ops_readonly` | Reporting role password |
| `KEYCLOAK_ADMIN`, `KEYCLOAK_ADMIN_PASSWORD` | `admin`, `admin` | Keycloak bootstrap admin |
| `KC_ISSUER` | `http://keycloak:8180/realms/byt` | Token issuer for REST; keys are fetched from it |
| `KC_PUBLIC_ISSUER` | `http://localhost:8180/realms/byt` | Second accepted issuer (the address browsers and scripts use) |
| `BYT_INTEGRATION_SECRET` | `byt-integration-dev` | Client secret of `byt-integration` |
| `WS_INTG01_PASSWORD` | `intg01-dev` | Password of the SOAP user `INTG01` |
| `AIRLINE_HUB_URL`, `AIRLINE_HUB_KEY`, `AIRLINE_EVENT_SECRET` | `http://airline-hub-stub:8090`, `hub-dev-key`, `hub-event-secret` | Airline hub address, API key, and the secret that signs events the hub sends |
| `REFUND_AUTO_APPROVE_PAISE` | `1000000` | Refunds up to this amount are approved automatically |
| `WEBHOOK_WORKERS` | `4` | Dispatcher threads |
| `SOAP_POOL_SIZE`, `SOAP_QUEUE_CAPACITY` | `4`, `50` | SOAP worker pool |
| `RPT_REFRESH_CRON` | `0 */5 * * * *` | Reporting refresh |
| `BYT_CLOCK_DATE` | empty | Fixes "today" (`YYYY-MM-DD`) |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | empty | OTLP/HTTP collector base URL, for example `http://collector:4318` |
| `LOG_LEVEL` | `info` | Root log level |
| `TZ` | `Asia/Kolkata` | Container time zone |
| `KEYCLOAK_PUBLIC_URL` | `http://localhost:8180` | Keycloak address the web app is configured with (`byt-web` reads it as `KEYCLOAK_URL`) |

Further switches for `byt-core` (set as environment variables or Spring properties): `BYT_JOBS_ENABLED=false`
stops all scheduled jobs from firing by themselves; `BYT_HUB_TIMEOUT_MS` changes the 15-second hub timeout;
`BYT_WEBHOOK_TIMEOUT_MS` the 2-second delivery timeout.

Everything in `.env.example` is a development value; production values come from the platform team's vault.

## Identity

Keycloak realm `byt`, imported on first start. Realm roles: `traveller`, `travel_admin`, `support_agent`,
`support_supervisor`, `finance_approver`, `ops_analyst`, `integration`. Users carry a `corp_cd` attribute
(four-letter company code) that is mapped to the access token claim of the same name; roles are in
`realm_access.roles`. Access tokens last 5 minutes, refresh tokens 30 minutes, SSO sessions 8 hours.

| Client | Type | Use |
|---|---|---|
| `byt-web` | public, PKCE, redirect `http://localhost:3000/*` | The web app |
| `byt-integration` | confidential, service account with role `integration` | Partners and internal tools (secret `BYT_INTEGRATION_SECRET`) |
| `byt-cli` | public, direct access grants | Scripts and tests |

All three get the audience `byt-api` in their tokens. Applications that integrate with BYT register their own
client in the realm.

Development users (password `changeme`), one per role; the two travellers match records in the development seed:

| User | Role | Notes |
|---|---|---|
| `traveller@meridianbank.example` | `traveller` | Meridian Bank employee (`corp_cd` MRDN) |
| `asha.sharma@example.com` | `traveller` | Consumer |
| `travel.admin@meridianbank.example` | `travel_admin` | `corp_cd` MRDN |
| `agent@bakeyourtrip.example` | `support_agent` | |
| `supervisor@bakeyourtrip.example` | `support_supervisor` | |
| `finance@bakeyourtrip.example` | `finance_approver` | |
| `ops@bakeyourtrip.example` | `ops_analyst` | |

The Keycloak admin console is at http://localhost:8180 (`KEYCLOAK_ADMIN` / `KEYCLOAK_ADMIN_PASSWORD`). SOAP does
not use Keycloak: its user `INTG01` lives in `WS_USER`.

## Reporting database

Schema `rpt` holds one materialized view per business table (same names and columns as `core`) and
`rpt.RPT_REFRESH_LOG(REFRESHED_AT)`. The job `rpt-refresh` refreshes all views concurrently on `RPT_REFRESH_CRON`
(and once at startup) and appends a log row, so reporting data lags production by up to five minutes.

Connection for operations analysts: `postgresql://ops_readonly:<OPS_READONLY_PASSWORD>@localhost:5432/byt`.

The role `ops_readonly` can use schema `rpt` and read its views, nothing else: no access to `core`, no writes
(`default_transaction_read_only = on`), a 10-second `statement_timeout`, and `search_path = rpt`.

## Jobs

| Job | Schedule | What it does |
|---|---|---|
| `refund-posting` | every 10 minutes | For each refund approved more than 30 minutes ago and not yet posted: writes a ledger credit, sets the refund to `D` and emits `refund.status_changed`. About 3 percent of postings are written as failed (`POST_STS 'F'`) and retried the next day |
| `flight-status-poll` | every 10 minutes | Refreshes `FLT_STAT` from the hub for departures in the next 48 hours; stops early after three consecutive hub failures |
| `rpt-refresh` | `RPT_REFRESH_CRON` | Reporting refresh, above |
| `webhook-dispatch` | continuous | Delivers stored events; retries are persisted (see `webhooks.md`) |

Jobs log with `channel=job` and `operation` set, and expose Micrometer counters (`byt.job.*`). A run that
overlaps an unfinished one is skipped.

## Health, logs, tracing

- **Health.** `GET /actuator/health` (liveness and readiness through `/actuator/health/liveness` and
  `/actuator/health/readiness`). Unauthenticated. The web container answers `/healthz`.
- **Logs.** One JSON object per line on stdout: `ts`, `level`, `service`, `msg`, `logger`, plus `request_id`,
  `trace_id`, `span_id`, `channel` (`rest`, `soap`, `webhook`, `job`), `path` or `operation`, `status`,
  `duration_ms` and `principal` on request lines. Every response carries `X-Request-Id`.
- **Tracing.** W3C `traceparent` is honoured on REST and SOAP and trace ids are always logged. Spans are exported
  over OTLP when `OTEL_EXPORTER_OTLP_ENDPOINT` is set.

## Airline hub

`byt-core` calls the hub at `AIRLINE_HUB_URL` with header `X-Hub-Key` (`/hub/v1/flights/...`,
`/hub/v1/cancellations`, `/hub/v1/refunds`, `/hub/v1/reissues`) and receives flight events at
`POST /internal/airline-events`, signed with `X-Hub-Signature` (hex HMAC-SHA256 of the body with
`AIRLINE_EVENT_SECRET`). A bad signature is a 401. Events can repeat; the latest per flight wins. The
development stub answers every call with a fixed success; tickets starting `9999` are refused and tickets
starting `9998` get a 503, for trying the error paths.

## Backups and restore

The only state is the Postgres database `byt`.

```sh
# backup (custom format, schema core only; rpt is rebuilt by rpt-refresh)
docker compose exec -T postgres pg_dump -U postgres -d byt -n core -Fc > byt-core-$(date +%F).dump

# restore into an empty database that has the roles from db/init/01-init.sh
docker compose exec -T postgres pg_restore -U postgres -d byt --clean --if-exists < byt-core-2026-12-01.dump
```

After a restore, start `byt-core`; Flyway checks the migration history and `rpt-refresh` repopulates the
reporting views. Keycloak keeps its development data in its own container; realm changes belong in
`keycloak/realm-byt.json`.

## Upgrades

Migrations are applied by `byt-core` on startup (`db/migrations`, Flyway schema `core`). Deploy the new image,
let it become ready, then retire the old one. Migrations are forward only.
