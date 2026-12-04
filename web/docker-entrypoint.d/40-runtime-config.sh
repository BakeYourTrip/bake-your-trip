#!/bin/sh
# Writes /config.js from the container environment so one image serves any Keycloak address.
set -eu

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8180}"
KEYCLOAK_REALM="${KEYCLOAK_REALM:-byt}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID:-byt-web}"

cat > /usr/share/nginx/html/config.js <<EOF
window.__BYT_CONFIG__ = { keycloakUrl: "${KEYCLOAK_URL}", realm: "${KEYCLOAK_REALM}", clientId: "${KEYCLOAK_CLIENT_ID}" };
EOF
