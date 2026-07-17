#!/usr/bin/env bash
# Builds and starts the app + Postgres via Docker Compose. This is the recommended way to run
# the project, with no local JDK/Gradle install required.
set -euo pipefail
cd "$(dirname "$0")/.."

echo "Building and starting FirstClub Membership (app + postgres)..."
docker compose up --build -d

echo
echo "Waiting for the app to become healthy..."
for _ in $(seq 1 30); do
  if curl -sf http://localhost:8080/actuator/health >/dev/null 2>&1; then
    echo "Up: http://localhost:8080"
    echo "Swagger UI: http://localhost:8080/swagger-ui.html"
    exit 0
  fi
  sleep 2
done

echo "Still starting, check logs with: docker compose logs -f app"
