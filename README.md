# BakeYourTrip platform

BakeYourTrip (BYT) sells flights to consumers and to companies. This repository holds the platform: the Java
service `byt-core` (REST, SOAP, webhooks, scheduled jobs), its database, the identity realm, the airline hub stub
used in development, and the web app.

```text
byt-web (React, nginx :3000) --> byt-core (:8080) --> Postgres 16 (:5432, schemas core and rpt)
        \--> Keycloak (:8180, realm byt)       \--> airline hub (:8090 in development: WireMock stub)
```

## Run it

Needs Docker with Compose.

```sh
cp .env.example .env     # first time only
make up                  # postgres, keycloak, byt-core, byt-web and the airline hub stub
make seed                # development data (once, on a database that has only the migrations)
```

The first start builds the images and takes a few minutes; `byt-core` is ready when
`http://localhost:8080/actuator/health` reports `UP`. `make down` stops the stack and keeps the database;
`docker compose --profile '*' down -v` also removes it.

| What | Where |
|---|---|
| Web app | http://localhost:3000 |
| REST API | http://localhost:8080/api/v2 |
| SOAP services | http://localhost:8080/ws (`make wsdl` prints the WSDL URLs) |
| Health | http://localhost:8080/actuator/health |
| Keycloak | http://localhost:8180/realms/byt (admin console: `admin` / `admin`) |
| Airline hub stub | http://localhost:8090 |
| Reporting database | `postgresql://ops_readonly:ops_readonly@localhost:5432/byt` |

## Development logins

Password `changeme` for every user in realm `byt`:

| User | Role | Sees |
|---|---|---|
| `traveller@meridianbank.example` | `traveller` | My trips (company employee) |
| `asha.sharma@example.com` | `traveller` | My trips (consumer) |
| `travel.admin@meridianbank.example` | `travel_admin` | Meridian Bank's bookings |
| `agent@bakeyourtrip.example` | `support_agent` | Support search and booking view |
| `supervisor@bakeyourtrip.example` | `support_supervisor` | Support views, Parameters |
| `finance@bakeyourtrip.example` | `finance_approver` | Refund queue |
| `ops@bakeyourtrip.example` | `ops_analyst` | Reporting database only |

SOAP user `INTG01`, password `intg01-dev`. Integration client `byt-integration`, secret `byt-integration-dev`.
These are development values; see `docs/operations.md`.

A token for scripts:

```sh
curl -s -d grant_type=password -d client_id=byt-cli -d username=agent@bakeyourtrip.example -d password=changeme \
  http://localhost:8180/realms/byt/protocol/openid-connect/token
```

## Build and test

```sh
make test                # ./mvnw test (needs Docker for Testcontainers) and the web tests
./mvnw -pl core test     # service tests only
cd web && npm test       # web tests only
```

`BYT_CLOCK_DATE` (`YYYY-MM-DD`) fixes "today" for repeatable runs. Images build for linux/amd64 and linux/arm64.

## Layout

```text
core/                 the service (com.bakeyourtrip): booking, traveller, trip, notify, refund, farerule,
                      cancel, reissue, payment, webhook, supplier, askbyt, reporting, security, common
db/migrations         Flyway V1 to V7        db/init       database and role creation
db/dev-seed           development data       keycloak/     realm import
stubs/airline-hub     WireMock mappings      web/          React app, nginx.conf, Dockerfile
openapi/              generated REST contract (make openapi)
docs/                 architecture, REST API, SOAP services, webhooks, operations
```

Configuration is by environment variables; `.env.example` lists them and `docs/operations.md` explains them.
