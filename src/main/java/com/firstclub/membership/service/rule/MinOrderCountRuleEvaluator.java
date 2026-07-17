package com.firstclub.membership.service.rule;

import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.entity.enums.RuleType;
import org.springframework.stereotype.Component;

@Component
public class MinOrderCountRuleEvaluator implements TierRuleEvaluator {

    @Override
    public RuleType getSupportedType() {
        return RuleType.MIN_ORDER_COUNT;
    }

    @Override
    public boolean isSatisfied(TierRule rule, User user, UserOrderStats stats) {
        if (stats == null || rule.getThresholdValue() == null) {
            return false;
        }
        return stats.getOrderCount() >= rule.getThresholdValue().intValue();
    }
}
