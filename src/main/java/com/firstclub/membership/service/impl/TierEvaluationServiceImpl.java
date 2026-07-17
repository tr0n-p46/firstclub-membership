package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.dto.response.TierEvaluationResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.TierRuleRepository;
import com.firstclub.membership.service.SubscriptionService;
import com.firstclub.membership.service.TierEvaluationService;
import com.firstclub.membership.service.UserOrderStatsService;
import com.firstclub.membership.service.UserService;
import com.firstclub.membership.service.rule.TierRuleEvaluatorRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Evaluates a user's tier eligibility against the configured {@code TierRule}s. A tier's rules
 * are OR'd together, so satisfying any one qualifies the user for that tier; among all tiers
 * ranked above the user's current tier, the highest-ranked one whose rules are satisfied wins.
 * <p>
 * Auto-evaluation is upgrade-only and never moves a user down. Order activity fluctuates month to
 * month, and demoting a user the moment this month's numbers dip would be a poor product
 * experience. Manual downgrade remains available through {@link SubscriptionService} for cases
 * where that's actually wanted, such as an admin action.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TierEvaluationServiceImpl implements TierEvaluationService {

    private static final Logger log = LoggerFactory.getLogger(TierEvaluationServiceImpl.class);

    private final UserService userService;
    private final UserOrderStatsService userOrderStatsService;
    private final MembershipTierRepository tierRepository;
    private final TierRuleRepository tierRuleRepository;
    private final TierRuleEvaluatorRegistry ruleEvaluatorRegistry;
    private final SubscriptionService subscriptionService;

    @Override
    public TierEvaluationResponse evaluate(Long userId) {
        User user = userService.getUserEntityOrThrow(userId);
        SubscriptionResponse activeSubscription = subscriptionService.getActiveForUser(userId);

        MembershipTier currentTier = tierRepository.findByCodeIgnoreCase(activeSubscription.tier().code())
                .orElseThrow(() -> new ResourceNotFoundException("MembershipTier", activeSubscription.tier().code()));

        UserOrderStats stats = userOrderStatsService.getCurrentMonthStats(userId);

        List<MembershipTier> candidates =
                tierRepository.findByActiveTrueAndRankGreaterThanOrderByRankDesc(currentTier.getRank());

        MembershipTier eligibleTier = findHighestEligibleTier(candidates, user, stats).orElse(currentTier);
        boolean tierChanged = !eligibleTier.getId().equals(currentTier.getId());

        SubscriptionResponse resultingSubscription = activeSubscription;
        if (tierChanged) {
            resultingSubscription = subscriptionService.upgradeTier(activeSubscription.id(), eligibleTier.getId());
            log.info("Auto tier evaluation upgraded user {} from {} to {}", userId, currentTier.getCode(), eligibleTier.getCode());
        }

        return TierEvaluationResponse.builder()
                .userId(userId)
                .currentTierCode(currentTier.getCode())
                .eligibleTierCode(eligibleTier.getCode())
                .tierChanged(tierChanged)
                .evaluatedAt(Instant.now())
                .subscription(resultingSubscription)
                .build();
    }

    private Optional<MembershipTier> findHighestEligibleTier(List<MembershipTier> candidatesBestFirst,
                                                               User user, UserOrderStats stats) {
        for (MembershipTier candidate : candidatesBestFirst) {
            List<TierRule> rules = tierRuleRepository.findByTierId(candidate.getId());
            boolean anyRuleSatisfied = rules.stream()
                    .anyMatch(rule -> ruleEvaluatorRegistry.get(rule.getRuleType()).isSatisfied(rule, user, stats));
            if (anyRuleSatisfied) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }
}
