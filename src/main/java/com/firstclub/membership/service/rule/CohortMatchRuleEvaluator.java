package com.firstclub.membership.service.rule;

import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.entity.enums.RuleType;
import org.springframework.stereotype.Component;

@Component
public class CohortMatchRuleEvaluator implements TierRuleEvaluator {

    @Override
    public RuleType getSupportedType() {
        return RuleType.COHORT_MATCH;
    }

    @Override
    public boolean isSatisfied(TierRule rule, User user, UserOrderStats stats) {
        if (user.getCohort() == null || rule.getCohortValue() == null) {
            return false;
        }
        return user.getCohort().equalsIgnoreCase(rule.getCohortValue());
    }
}
