package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.dto.response.TierEvaluationResponse;
import com.firstclub.membership.dto.response.TierResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierRule;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.entity.enums.RuleType;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.TierRuleRepository;
import com.firstclub.membership.service.impl.TierEvaluationServiceImpl;
import com.firstclub.membership.service.rule.CohortMatchRuleEvaluator;
import com.firstclub.membership.service.rule.MinOrderCountRuleEvaluator;
import com.firstclub.membership.service.rule.MinOrderValueRuleEvaluator;
import com.firstclub.membership.service.rule.TierRuleEvaluatorRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Uses the real {@link TierRuleEvaluatorRegistry} wired with the real strategy implementations,
 * so this also exercises the Strategy pattern wiring end to end. Only the repositories and
 * collaborating services are mocked.
 */
@ExtendWith(MockitoExtension.class)
class TierEvaluationServiceImplTest {

    @Mock
    private UserService userService;
    @Mock
    private UserOrderStatsService userOrderStatsService;
    @Mock
    private MembershipTierRepository tierRepository;
    @Mock
    private TierRuleRepository tierRuleRepository;
    @Mock
    private SubscriptionService subscriptionService;

    private TierEvaluationServiceImpl tierEvaluationService;

    private final MembershipTier silver = MembershipTier.builder().id(100L).code("SILVER").name("Silver").rank(1).active(true).build();
    private final MembershipTier gold = MembershipTier.builder().id(101L).code("GOLD").name("Gold").rank(2).active(true).build();
    private final MembershipTier platinum = MembershipTier.builder().id(102L).code("PLATINUM").name("Platinum").rank(3).active(true).build();

    @BeforeEach
    void setUp() {
        TierRuleEvaluatorRegistry registry = new TierRuleEvaluatorRegistry(
                List.of(new MinOrderCountRuleEvaluator(), new MinOrderValueRuleEvaluator(), new CohortMatchRuleEvaluator()));
        tierEvaluationService = new TierEvaluationServiceImpl(
                userService, userOrderStatsService, tierRepository, tierRuleRepository, registry, subscriptionService);

        User user = User.builder().id(1L).name("Ada").email("ada@example.com").build();
        when(userService.getUserEntityOrThrow(1L)).thenReturn(user);

        SubscriptionResponse activeSubscription = SubscriptionResponse.builder()
                .id(500L)
                .userId(1L)
                .tier(TierResponse.builder().id(100L).code("SILVER").rank(1).build())
                .build();
        when(subscriptionService.getActiveForUser(1L)).thenReturn(activeSubscription);
        when(tierRepository.findByCodeIgnoreCase("SILVER")).thenReturn(Optional.of(silver));

        // Best-ranked-first, matching MembershipTierRepository#findByActiveTrueAndRankGreaterThanOrderByRankDesc.
        when(tierRepository.findByActiveTrueAndRankGreaterThanOrderByRankDesc(1)).thenReturn(List.of(platinum, gold));

        when(tierRuleRepository.findByTierId(102L)).thenReturn(
                List.of(TierRule.builder().tier(platinum).ruleType(RuleType.MIN_ORDER_COUNT).thresholdValue(BigDecimal.valueOf(15)).build()));
        when(tierRuleRepository.findByTierId(101L)).thenReturn(
                List.of(TierRule.builder().tier(gold).ruleType(RuleType.MIN_ORDER_COUNT).thresholdValue(BigDecimal.valueOf(5)).build()));
    }

    @Test
    void evaluate_upgradesToTheHighestTierWhoseRulesAreSatisfied() {
        UserOrderStats stats = UserOrderStats.builder().orderCount(6).totalOrderValue(BigDecimal.ZERO).build();
        when(userOrderStatsService.getCurrentMonthStats(1L)).thenReturn(stats);

        SubscriptionResponse upgraded = SubscriptionResponse.builder().id(500L).userId(1L)
                .tier(TierResponse.builder().id(101L).code("GOLD").rank(2).build()).build();
        when(subscriptionService.upgradeTier(500L, 101L)).thenReturn(upgraded);

        TierEvaluationResponse response = tierEvaluationService.evaluate(1L);

        assertThat(response.currentTierCode()).isEqualTo("SILVER");
        assertThat(response.eligibleTierCode()).isEqualTo("GOLD");
        assertThat(response.tierChanged()).isTrue();
        verify(subscriptionService).upgradeTier(500L, 101L);
    }

    @Test
    void evaluate_leavesTierUnchangedWhenNoRuleIsSatisfied() {
        UserOrderStats stats = UserOrderStats.builder().orderCount(1).totalOrderValue(BigDecimal.ZERO).build();
        when(userOrderStatsService.getCurrentMonthStats(1L)).thenReturn(stats);

        TierEvaluationResponse response = tierEvaluationService.evaluate(1L);

        assertThat(response.eligibleTierCode()).isEqualTo("SILVER");
        assertThat(response.tierChanged()).isFalse();
        verify(subscriptionService, never()).upgradeTier(eq(500L), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void evaluate_treatsMissingOrderStatsAsNoActivity() {
        when(userOrderStatsService.getCurrentMonthStats(1L)).thenReturn(null);

        TierEvaluationResponse response = tierEvaluationService.evaluate(1L);

        assertThat(response.tierChanged()).isFalse();
    }
}
