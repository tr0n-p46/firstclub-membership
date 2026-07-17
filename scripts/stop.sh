#!/usr/bin/env bash
# Stops and removes the containers started by start.sh. Pass -v to also drop the Postgres volume,
# which wipes all data (Flyway will re-seed on the next start).
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ "${1:-}" == "-v" ]]; then
  docker compose down -v
else
  docker compose down
fi
