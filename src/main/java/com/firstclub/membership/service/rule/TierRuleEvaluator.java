package com.firstclub.membership.service.rule;

import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.entity.enums.RuleType;

/**
 * Strategy for evaluating one {@link com.firstclub.membership.entity.enums.RuleType} of tier
 * eligibility criterion. Adding a new criterion, such as account age, means adding a new
 * {@link RuleType} constant and one new implementation of this interface. {@link
 * TierRuleEvaluatorRegistry} picks it up automatically through component scanning, and nothing
 * in {@link com.firstclub.membership.service.impl.TierEvaluationServiceImpl} changes.
 */
public interface TierRuleEvaluator {

    RuleType getSupportedType();

    /**
     * @param stats the user's order stats for the month being evaluated; may be {@code null} if
     *              the user has no recorded activity yet, which every implementation must treat
     *              as "criterion not met" rather than throwing.
     */
    boolean isSatisfied(TierRule rule, User user, UserOrderStats stats);
}
