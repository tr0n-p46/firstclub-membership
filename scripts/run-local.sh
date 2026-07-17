#!/usr/bin/env bash
# Runs the app directly on the host (requires a local JDK 21 + Gradle install), against a
# throwaway Postgres container. Use this instead of Docker Compose when you want fast
# edit/rebuild cycles.
#
# This is a pure Java/Gradle service with no Python component, so there is no venv step here.
set -euo pipefail
cd "$(dirname "$0")/.."

CONTAINER_NAME="firstclub-membership-db-local"

if ! docker ps --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
  echo "Starting local Postgres container..."
  docker run -d --name "$CONTAINER_NAME" \
    -e POSTGRES_DB=firstclub_membership \
    -e POSTGRES_USER=firstclub \
    -e POSTGRES_PASSWORD=firstclub \
    -p 5432:5432 \
    postgres:16-alpine
  echo "Waiting for Postgres to accept connections..."
  until docker exec "$CONTAINER_NAME" pg_isready -U firstclub >/dev/null 2>&1; do
    sleep 1
  done
else
  echo "Reusing existing Postgres container: $CONTAINER_NAME"
fi

export DB_URL="jdbc:postgresql://localhost:5432/firstclub_membership"
export DB_USERNAME="firstclub"
export DB_PASSWORD="firstclub"

if command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD="gradle"
elif [[ -x "./gradlew" ]]; then
  GRADLE_CMD="./gradlew"
else
  echo "No Gradle wrapper or local 'gradle' found on PATH." >&2
  echo "Install Gradle 8.x, or run 'gradle wrapper' once to generate ./gradlew, then re-run this script." >&2
  exit 1
fi

echo "Starting the app with $GRADLE_CMD bootRun ..."
"$GRADLE_CMD" bootRun
