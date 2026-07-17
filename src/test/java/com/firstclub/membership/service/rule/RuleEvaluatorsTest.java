package com.firstclub.membership.service.rule;

import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.entity.enums.RuleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RuleEvaluatorsTest {

    private final MinOrderCountRuleEvaluator minOrderCountEvaluator = new MinOrderCountRuleEvaluator();
    private final MinOrderValueRuleEvaluator minOrderValueEvaluator = new MinOrderValueRuleEvaluator();
    private final CohortMatchRuleEvaluator cohortMatchEvaluator = new CohortMatchRuleEvaluator();

    @Test
    void minOrderCount_satisfiedWhenCountMeetsThreshold() {
        TierRule rule = TierRule.builder().ruleType(RuleType.MIN_ORDER_COUNT).thresholdValue(BigDecimal.valueOf(5)).build();
        UserOrderStats stats = UserOrderStats.builder().orderCount(5).totalOrderValue(BigDecimal.ZERO).build();

        assertThat(minOrderCountEvaluator.isSatisfied(rule, someUser(), stats)).isTrue();
    }

    @Test
    void minOrderCount_notSatisfiedBelowThreshold() {
        TierRule rule = TierRule.builder().ruleType(RuleType.MIN_ORDER_COUNT).thresholdValue(BigDecimal.valueOf(5)).build();
        UserOrderStats stats = UserOrderStats.builder().orderCount(4).totalOrderValue(BigDecimal.ZERO).build();

        assertThat(minOrderCountEvaluator.isSatisfied(rule, someUser(), stats)).isFalse();
    }

    @Test
    void minOrderCount_notSatisfiedWhenStatsMissing() {
        TierRule rule = TierRule.builder().ruleType(RuleType.MIN_ORDER_COUNT).thresholdValue(BigDecimal.valueOf(5)).build();

        assertThat(minOrderCountEvaluator.isSatisfied(rule, someUser(), null)).isFalse();
    }

    @Test
    void minOrderValue_satisfiedWhenValueMeetsThreshold() {
        TierRule rule = TierRule.builder().ruleType(RuleType.MIN_ORDER_VALUE).thresholdValue(BigDecimal.valueOf(5000)).build();
        UserOrderStats stats = UserOrderStats.builder().orderCount(1).totalOrderValue(BigDecimal.valueOf(5000)).build();

        assertThat(minOrderValueEvaluator.isSatisfied(rule, someUser(), stats)).isTrue();
    }

    @Test
    void minOrderValue_notSatisfiedBelowThreshold() {
        TierRule rule = TierRule.builder().ruleType(RuleType.MIN_ORDER_VALUE).thresholdValue(BigDecimal.valueOf(5000)).build();
        UserOrderStats stats = UserOrderStats.builder().orderCount(1).totalOrderValue(BigDecimal.valueOf(4999.99)).build();

        assertThat(minOrderValueEvaluator.isSatisfied(rule, someUser(), stats)).isFalse();
    }

    @Test
    void cohortMatch_satisfiedOnCaseInsensitiveMatch() {
        TierRule rule = TierRule.builder().ruleType(RuleType.COHORT_MATCH).cohortValue("VIP").build();
        User user = User.builder().cohort("vip").build();

        assertThat(cohortMatchEvaluator.isSatisfied(rule, user, null)).isTrue();
    }

    @Test
    void cohortMatch_notSatisfiedWhenUserHasNoCohort() {
        TierRule rule = TierRule.builder().ruleType(RuleType.COHORT_MATCH).cohortValue("VIP").build();

        assertThat(cohortMatchEvaluator.isSatisfied(rule, someUser(), null)).isFalse();
    }

    private User someUser() {
        return User.builder().name("Test User").email("test@example.com").build();
    }
}
