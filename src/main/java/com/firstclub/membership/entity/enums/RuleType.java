package com.firstclub.membership.entity.enums;

/**
 * The catalog of tier-eligibility criteria the platform knows how to evaluate. Each value has a
 * matching {@link com.firstclub.membership.service.rule.TierRuleEvaluator} strategy. A new rule
 * *type* needs a new strategy class; a new threshold for an existing rule type on a given tier
 * is pure data via {@code tier_rules}.
 */
public enum RuleType {
    MIN_ORDER_COUNT,
    MIN_ORDER_VALUE,
    COHORT_MATCH
}
