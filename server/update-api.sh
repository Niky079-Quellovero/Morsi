#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
EXPECTED_VERSION="0.6.2-alpha.1"
HEALTH_URL="http://127.0.0.1:8085/api/v1/health"

echo "Validating Docker Compose configuration..."
docker compose config --quiet

echo "Building only the Morsi API image..."
docker compose build api

echo "Recreating only the API service (database and volumes are untouched)..."
docker compose up -d --no-deps api

echo "Waiting for API version ${EXPECTED_VERSION}..."
for attempt in $(seq 1 30); do
    response="$(curl --silent --show-error --fail --max-time 3 "$HEALTH_URL" 2>/dev/null || true)"
    if printf '%s' "$response" | grep -Fq "\"version\":\"$EXPECTED_VERSION\""; then
        printf '%s\n' "$response"
        echo "Morsi API ${EXPECTED_VERSION} is online."
        exit 0
    fi
    sleep 2
done

echo "ERROR: API did not report ${EXPECTED_VERSION}."
echo "Recent API logs:"
docker compose logs --tail=80 api
exit 1
