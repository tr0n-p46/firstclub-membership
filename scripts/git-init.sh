#!/usr/bin/env bash
# Initializes git and replays the project as a sequence of meaningful commits, grouped the same
# way the project was actually built (scaffold -> domain -> persistence -> API layer -> config ->
# tests -> docs), rather than a single "initial commit" dump.
#
# Safe to run once. If a .git directory already exists, this script does nothing (see the guard
# below) so it won't clobber history you've already built on top of this.
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ -d .git ]]; then
  echo ".git already exists, skipping (this script only runs against a fresh checkout)."
  exit 0
fi

if ! git config user.email >/dev/null 2>&1; then
  echo "git user.name/user.email are not configured. Set them first, e.g.:" >&2
  echo "  git config --global user.name \"Your Name\"" >&2
  echo "  git config --global user.email \"you@example.com\"" >&2
  exit 1
fi

git init -b main >/dev/null
commit() {
  local message="$1"
  shift
  git add "$@" -f
  git commit -q -m "$message"
  echo "  + $message"
}

echo "Building commit history..."

commit "Initial project structure: Gradle build, Docker, base config" \
  build.gradle settings.gradle Dockerfile docker-compose.yml .dockerignore .gitignore \
  src/main/resources/application.yml \
  src/main/java/com/firstclub/membership/MembershipApplication.java \
  src/main/java/com/firstclub/membership/config/OpenApiConfig.java \
  src/main/java/com/firstclub/membership/config/RequestIdFilter.java

commit "Domain model: entities and enums" \
  src/main/java/com/firstclub/membership/entity

commit "Persistence layer: Spring Data JPA repositories" \
  src/main/java/com/firstclub/membership/repository

commit "API contracts: request/response DTOs and mappers" \
  src/main/java/com/firstclub/membership/dto \
  src/main/java/com/firstclub/membership/mapper

commit "Error handling: domain exceptions and global exception handler" \
  src/main/java/com/firstclub/membership/exception

commit "Tier eligibility rule engine (Strategy pattern)" \
  src/main/java/com/firstclub/membership/service/rule

commit "Business logic: plan/tier/subscription/tier-evaluation services" \
  src/main/java/com/firstclub/membership/service

commit "REST API: controllers" \
  src/main/java/com/firstclub/membership/controller

commit "Database migrations: schema + seed reference data" \
  src/main/resources/db/migration

commit "Caching, retry, and coverage reporting" \
  src/main/java/com/firstclub/membership/config/CacheConfig.java \
  src/main/java/com/firstclub/membership/config/RetryConfig.java \
  src/main/java/com/firstclub/membership/service/impl/PlanServiceImpl.java \
  src/main/java/com/firstclub/membership/service/impl/TierServiceImpl.java \
  src/main/java/com/firstclub/membership/service/impl/UserOrderStatsServiceImpl.java \
  build.gradle

commit "Tests: unit tests and Testcontainers-based integration tests" \
  src/test

commit "Docs and helper scripts" \
  README.md openapi.yaml scripts

echo
echo "Done. git log --oneline:"
git log --oneline
