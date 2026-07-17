package com.firstclub.membership.service.rule;

import com.firstclub.membership.entity.enums.RuleType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Collects every {@link TierRuleEvaluator} bean Spring knows about and indexes it by the
 * {@link RuleType} it supports. The mapping is built once from whatever evaluators exist on the
 * classpath, so a new evaluator class is enough to wire it in; nothing here changes.
 */
@Component
public class TierRuleEvaluatorRegistry {

    private final Map<RuleType, TierRuleEvaluator> evaluatorsByType;

    public TierRuleEvaluatorRegistry(List<TierRuleEvaluator> evaluators) {
        this.evaluatorsByType = new EnumMap<>(RuleType.class);
        for (TierRuleEvaluator evaluator : evaluators) {
            evaluatorsByType.put(evaluator.getSupportedType(), evaluator);
        }
    }

    public TierRuleEvaluator get(RuleType ruleType) {
        TierRuleEvaluator evaluator = evaluatorsByType.get(ruleType);
        if (evaluator == null) {
            throw new IllegalStateException("No TierRuleEvaluator registered for rule type: " + ruleType);
        }
        return evaluator;
    }
}
