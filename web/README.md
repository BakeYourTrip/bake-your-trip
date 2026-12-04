# byt-web

The BakeYourTrip web app: React 18, Vite, TypeScript, React Router, TanStack Query and `keycloak-js`.

People sign in through Keycloak (realm `byt`, client `byt-web`, PKCE). What they see depends on their realm roles:

| Role | Pages |
|---|---|
| `traveller` | My trips, trip detail |
| `travel_admin` | Company bookings, trip detail |
| `support_agent`, `support_supervisor` | Support search, booking view |
| `finance_approver` | Refund queue |
| `support_supervisor` | Parameters |

The Ask BYT chat is on every page for signed-in users.

## Run

```sh
npm install
npm run dev        # http://localhost:3000, proxies /api to localhost:8080
npm test
npm run lint
npm run build
```

## Settings

`public/config.js` holds the Keycloak address for local development. In the container, `docker-entrypoint.d/40-runtime-config.sh` writes it from `KEYCLOAK_URL`, `KEYCLOAK_REALM` and `KEYCLOAK_CLIENT_ID`.

nginx serves the build, falls back to `index.html` for client routes, and proxies `/api/` to `byt-core:8080`.
