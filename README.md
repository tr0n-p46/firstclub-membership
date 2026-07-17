# FirstClub Membership Program

Backend service for a tiered, subscription-based membership program: Monthly/Quarterly/Yearly
plans, configurable Silver/Gold/Platinum tiers with configurable benefits, subscribe/upgrade/
downgrade/cancel, expiry tracking, and criteria-based tier progression driven by order count,
order value, and cohort membership.

Scope is intentionally limited to the problem statement: no auth, no payments, no coupon
redemption engine, no audit-history table. Where the brief was ambiguous, the decision taken is
documented in [Design decisions](#design-decisions) rather than assumed silently.

## Prerequisites

- Docker and Docker Compose (recommended path), or
- JDK 21 and Gradle 8.x for a local run without Docker

## Quick start

```bash
./scripts/start.sh
```

Builds the app in a `gradle:8.7-jdk21` container, starts it alongside Postgres 16, runs Flyway
migrations, and seeds reference data. Once healthy:

- API: `http://localhost:8080/api/v1`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health: `http://localhost:8080/actuator/health`

Stop with `./scripts/stop.sh` (`-v` also drops the Postgres volume).

Without Docker: `./scripts/run-local.sh` starts a throwaway local Postgres container and runs
`gradle bootRun` against it. No `gradlew` wrapper is committed (see [Running locally](#running-locally-without-docker)).

## Architecture

Layered: controller -> service -> repository -> database.

```
Controller   REST endpoints, request validation
Service      business rules, transactions
Repository   Spring Data JPA
Postgres
```

Tier-eligibility criteria sit behind a Strategy interface (`TierRuleEvaluator`) so new criteria
are new classes, not new branches in existing code. Tiers, benefits, and eligibility rules are
database rows rather than enums, so changing what a tier unlocks, or adding a new tier, is a data
change with no deployment.

## Folder structure

```
src/main/java/com/firstclub/membership/
├── MembershipApplication.java
├── config/          OpenAPI, request-id filter, cache and retry config
├── controller/       REST controllers
├── dto/
│   ├── request/      Validated request bodies
│   └── response/     Response payloads and the error envelope
├── entity/           JPA entities
│   └── enums/        PlanType, BenefitType, RuleType, SubscriptionStatus
├── exception/        Domain exceptions and the global exception handler
├── mapper/            Entity to DTO mapping
├── repository/       Spring Data JPA repositories
└── service/
    ├── impl/          Service implementations
    └── rule/          TierRuleEvaluator strategy implementations

src/main/resources/
├── application.yml
└── db/migration/      Flyway: schema (V1), seed data (V2)

src/test/java/com/firstclub/membership/
├── service/           Unit tests
└── integration/       Testcontainers + real HTTP tests

scripts/                start.sh, stop.sh, run-local.sh, git-init.sh
openapi.yaml            Static API spec
```

## Domain model

```
User 1──* Subscription *──1 MembershipPlan
              │
              *──1 MembershipTier 1──* TierBenefit *──1 Benefit
                                   1──* TierRule

User 1──* UserOrderStats (one row per user per calendar month)
```

| Entity | Purpose |
|---|---|
| `User` | Id, name, email, and a free-text `cohort` used by cohort-based tier rules. No auth in scope. |
| `MembershipPlan` | Billing cadence (`PlanType`: MONTHLY/QUARTERLY/YEARLY) plus price, currency, active flag. |
| `MembershipTier` | Silver/Gold/Platinum as data rows: `code`, `name`, `rank`, `active`. Adding a tier is an insert. |
| `Benefit` | Catalog of benefit types: free delivery, discount percentage, early access, priority support, exclusive coupon. |
| `TierBenefit` | Grants a benefit to a tier with a tier-specific value (e.g. `"10"` for a 10% discount). |
| `TierRule` | One eligibility criterion for a tier (min order count, min order value, or cohort match). Any one rule on a tier is sufficient. |
| `Subscription` | User's enrolment in a plan at a tier: `status`, `startDate`/`endDate`, and a `@Version` column for optimistic locking. |
| `UserOrderStats` | Rolling order count and value per user per calendar month, read by tier rules. Fed by a stand-in order-recording endpoint since checkout is out of scope. |

### Schema

`V1__init_schema.sql` creates a normalized schema with foreign keys and indexes on join columns,
plus a partial unique index (`subscriptions(user_id) WHERE status = 'ACTIVE'`) enforcing one
active subscription per user. `V2__seed_reference_data.sql` seeds plans, tiers, benefits, and
tier rules so the API is usable immediately after startup.

## Design decisions

**Tiers and benefits are database rows; plan cadence is a fixed enum.** The brief asks for
exactly three cadences but calls out tier benefits as needing to be configurable, so cadence is a
closed `PlanType` enum (duration-in-days stays type-safe) while tiers/benefits/rules are
data-driven. A new benefit *type* still needs a small class; granting an existing benefit to a
tier, or changing its value, does not.

**A tier's rules are OR'd, not AND'd.** "Criteria like: orders over X, order value, cohort" reads
as alternative qualifying signals. Satisfying any one `TierRule` attached to a tier qualifies the
user for it.

**Automatic tier evaluation only upgrades, never downgrades.** `POST
/users/{id}/tier-evaluation` moves a user up when they qualify for a higher tier. It does not
demote them automatically when this month's activity dips, since that's a product decision the
brief doesn't ask for. Manual downgrade remains available through the subscription API.

**Upgrade/downgrade changes tier only, not plan.** The brief lists "upgrade, downgrade (membership
tier)" as an action on an existing subscription; the plan and its price stay fixed for the
subscription's lifetime, so there's no proration to compute.

**Cancellation is immediate.** No grace period or period-end option, since the brief doesn't ask
for one. Modeled as `PUT .../cancel` rather than `DELETE` since nothing is removed; the
subscription stays readable in `CANCELLED` status.

**Expiry is tracked lazily.** A subscription past its `endDate` flips from `ACTIVE` to `EXPIRED`
the next time it's read or written, rather than via a scheduled job. See
[Future improvements](#future-improvements).

**No order/checkout system.** `POST /users/{id}/orders` is a small stand-in that feeds the
signals tier rules read, without building a commerce platform.

**No auth.** `userId` is passed directly. A real deployment would put an identity layer in front
of these APIs.

## Concurrency

**Two writes racing on the same subscription** (two upgrades, or an upgrade racing a cancel):
`Subscription` carries a Hibernate `@Version` column. Every update runs as `UPDATE ... WHERE id =
? AND version = ?`; a losing writer affects zero rows, Hibernate throws
`OptimisticLockingFailureException`, and `GlobalExceptionHandler` returns `409 Conflict`.
Optimistic locking was chosen over `SELECT ... FOR UPDATE` because these are low-frequency,
single-row, user-scoped writes where row locking would serialize traffic that rarely actually
conflicts. `SubscriptionConcurrencyIT` fires two real concurrent HTTP requests and asserts exactly
one succeeds.

**Duplicate active subscriptions.** The service checks for an existing active subscription before
inserting; a partial unique index (`subscriptions(user_id) WHERE status = 'ACTIVE'`) is the actual
guard, closing the race window the application check alone can't close. The losing insert fails
the constraint and surfaces as `409`.

**Retry.** `UserOrderStatsServiceImpl#recordOrder` retries automatically (3 attempts, exponential
backoff) on a lost optimistic-lock race, because reapplying an order-count increment is always
safe. Subscription tier changes do not auto-retry: reapplying "upgrade to Gold" after a concurrent
request already moved the subscription there is not a safe blind retry (the transition that was
valid may no longer be), so those conflicts are returned to the caller instead.

## Caching

`GET /plans` and `GET /tiers` are `@Cacheable`, backed by Spring's default in-memory
`ConcurrentMapCache`. Both are reference data with no mutating endpoint in this API, so there's no
invalidation to get wrong. Per-user data is never cached. A multi-instance deployment would need a
shared cache (Redis) instead; noted in Future improvements.

## Running locally without Docker

```bash
./scripts/run-local.sh
```

Starts a throwaway local Postgres container and runs `gradle bootRun` (or `./gradlew bootRun` if
a wrapper is present). No wrapper jar is committed here since it's a binary file; run `gradle
wrapper` once with a local Gradle install to generate one if you'd rather use `./gradlew`.

## Git setup

No history is included. `./scripts/git-init.sh` initializes the repo and replays it as a sequence
of commits grouped by layer (scaffold, domain, persistence, API, config, tests, docs) instead of
one dump commit.

## API reference

All endpoints are under `/api/v1`. Full request/response schemas: `/swagger-ui.html` when running,
or [`openapi.yaml`](openapi.yaml) for static review.

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/plans` | List active membership plans |
| `GET` | `/tiers` | List active tiers with configured benefits |
| `POST` | `/users` | Create a user |
| `GET` | `/users/{userId}` | Get a user |
| `GET` | `/users/{userId}/membership` | Get the user's current active subscription |
| `POST` | `/users/{userId}/orders` | Record an order, feeding tier-criteria stats |
| `POST` | `/users/{userId}/tier-evaluation` | Evaluate criteria, auto-upgrading if earned |
| `POST` | `/subscriptions` | Subscribe (plan + tier) |
| `GET` | `/subscriptions/{id}` | Get a subscription |
| `PUT` | `/subscriptions/{id}/upgrade` | Move to a higher-ranked tier |
| `PUT` | `/subscriptions/{id}/downgrade` | Move to a lower-ranked tier |
| `PUT` | `/subscriptions/{id}/cancel` | Cancel immediately |

Every failure returns the same JSON shape:

```json
{
  "timestamp": "2026-07-17T10:00:00Z",
  "status": 409,
  "errorCode": "DUPLICATE_ACTIVE_SUBSCRIPTION",
  "message": "User 42 already has an active subscription",
  "path": "/api/v1/subscriptions",
  "fieldErrors": null
}
```

### Walkthrough

```bash
BASE=http://localhost:8080/api/v1

curl -s $BASE/plans | jq
curl -s $BASE/tiers | jq

USER_ID=$(curl -s -X POST $BASE/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","email":"ada@example.com","cohort":"STUDENT"}' | jq -r .id)

# planId/tierId from the responses above
SUB_ID=$(curl -s -X POST $BASE/subscriptions \
  -H 'Content-Type: application/json' \
  -d "{\"userId\":$USER_ID,\"planId\":2,\"tierId\":1}" | jq -r .id)

curl -s $BASE/users/$USER_ID/membership | jq

# Gold needs 5+ orders this month (seeded rule)
for i in $(seq 1 6); do
  curl -s -X POST $BASE/users/$USER_ID/orders -H 'Content-Type: application/json' \
    -d '{"orderValue": 500}'
done

curl -s -X POST $BASE/users/$USER_ID/tier-evaluation | jq   # auto-upgrades to Gold

curl -s -X PUT $BASE/subscriptions/$SUB_ID/downgrade \
  -H 'Content-Type: application/json' -d '{"targetTierId": 1}' | jq

curl -s -X PUT $BASE/subscriptions/$SUB_ID/cancel | jq
```

## Testing

```bash
./gradlew test               # unit + integration tests, requires Docker for Testcontainers
./gradlew jacocoTestReport    # coverage -> build/reports/jacoco/test/html/index.html
```

20 unit tests plus 4 integration tests:

- `service/rule/RuleEvaluatorsTest`: each `TierRuleEvaluator` strategy in isolation.
- `service/SubscriptionServiceImplTest`: subscribe, upgrade/downgrade, cancel, lazy expiry, and
  their rejection paths.
- `service/TierEvaluationServiceImplTest`: tier selection logic, using the real
  `TierRuleEvaluatorRegistry` with real strategy beans rather than a mock.
- `integration/SubscriptionConcurrencyIT`: the two race conditions above, over real concurrent
  HTTP requests against a real Postgres instance.
- `integration/MembershipFlowIT`: the full user journey end to end, plus an invalid-transition
  check.

## Extensibility

- New tier: insert into `membership_tiers`, plus `tier_benefits`/`tier_rules` rows. No code change.
- New benefit grant, or a changed discount value: a row in `tier_benefits`. No code change.
- New tier-eligibility criterion: a `RuleType` constant and one `TierRuleEvaluator`
  implementation, auto-discovered by `TierRuleEvaluatorRegistry`. Nothing else changes.
- New benefit type: a `BenefitType` constant; existing tiers don't have it until granted.
- New plan cadence: the one place that needs a code change, since cadence is a closed set per the
  brief (see Design decisions).

## Out of scope

- Authentication and authorization
- Payment processing and a real checkout/order system
- A standalone coupon-redemption engine (coupons exist only as a benefit type)
- Subscription renewal / auto-renew billing
- An audit-history table (transitions are logged, not persisted as a separate history)

## Future improvements

- Audit trail: a `subscription_events` table recording every transition.
- Scheduled expiry job to flip lapsed subscriptions proactively instead of on next read.
- Idempotency keys on `POST /subscriptions` for client-side retry safety.
- Real order/checkout integration in place of the order-recording stand-in.
- AuthN/AuthZ so `userId` comes from an authenticated principal.
- Distributed cache (Redis) if this were deployed across multiple instances.
