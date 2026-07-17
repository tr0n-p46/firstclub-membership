-- Core schema for the FirstClub Membership Program.
-- Tiers, benefits, and rules are data-driven (see the V2 seed migration), so new tiers, new
-- benefit grants, and new rule thresholds never require a migration. Only a new benefit or rule
-- behaviour (a new BenefitType or RuleType enum constant) does.

CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL UNIQUE,
    cohort      VARCHAR(60),
    created_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE membership_plans (
    id                BIGSERIAL PRIMARY KEY,
    plan_type         VARCHAR(20) NOT NULL UNIQUE,
    name              VARCHAR(80) NOT NULL,
    price             NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    currency          VARCHAR(3) NOT NULL,
    is_active         BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE membership_tiers (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(40) NOT NULL UNIQUE,
    name        VARCHAR(80) NOT NULL,
    tier_rank   INT NOT NULL UNIQUE,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE benefits (
    id           BIGSERIAL PRIMARY KEY,
    type         VARCHAR(40) NOT NULL UNIQUE,
    name         VARCHAR(80) NOT NULL,
    description  VARCHAR(255)
);

-- Configurable grant of a benefit to a tier. Adding or removing a benefit for a tier, or
-- changing its configured value, is a data-only change with no deployment required.
CREATE TABLE tier_benefits (
    id            BIGSERIAL PRIMARY KEY,
    tier_id       BIGINT NOT NULL REFERENCES membership_tiers(id),
    benefit_id    BIGINT NOT NULL REFERENCES benefits(id),
    config_value  VARCHAR(255),
    UNIQUE (tier_id, benefit_id)
);
CREATE INDEX idx_tier_benefits_tier_id ON tier_benefits(tier_id);

-- Configurable eligibility criteria for a tier. Any one rule on a tier being satisfied qualifies
-- the user for that tier (see TierEvaluationServiceImpl).
CREATE TABLE tier_rules (
    id               BIGSERIAL PRIMARY KEY,
    tier_id          BIGINT NOT NULL REFERENCES membership_tiers(id),
    rule_type        VARCHAR(40) NOT NULL,
    threshold_value  NUMERIC(12, 2),
    cohort_value     VARCHAR(60)
);
CREATE INDEX idx_tier_rules_tier_id ON tier_rules(tier_id);

CREATE TABLE subscriptions (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES users(id),
    plan_id      BIGINT NOT NULL REFERENCES membership_plans(id),
    tier_id      BIGINT NOT NULL REFERENCES membership_tiers(id),
    status       VARCHAR(20) NOT NULL,
    start_date   DATE NOT NULL,
    end_date     DATE NOT NULL,
    version      BIGINT NOT NULL DEFAULT 0,
    created_at   TIMESTAMP NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP NOT NULL DEFAULT now(),
    CHECK (end_date >= start_date)
);
CREATE INDEX idx_subscriptions_plan_id ON subscriptions(plan_id);
CREATE INDEX idx_subscriptions_tier_id ON subscriptions(tier_id);

-- The concurrency guard for "duplicate subscription" races: at most one ACTIVE subscription per
-- user, enforced atomically by Postgres regardless of how many concurrent POST /subscriptions
-- requests arrive for the same user. See SubscriptionServiceImpl#subscribe for the two-layer
-- (app-level check + this constraint) defence.
CREATE UNIQUE INDEX uq_subscriptions_active_user ON subscriptions(user_id) WHERE status = 'ACTIVE';

CREATE TABLE user_order_stats (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL REFERENCES users(id),
    year_month          VARCHAR(7) NOT NULL,
    order_count         INT NOT NULL DEFAULT 0,
    total_order_value   NUMERIC(12, 2) NOT NULL DEFAULT 0,
    version             BIGINT NOT NULL DEFAULT 0,
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (user_id, year_month)
);
CREATE INDEX idx_user_order_stats_user_id ON user_order_stats(user_id);
