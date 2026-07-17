package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.enums.PlanType;
import com.firstclub.membership.entity.enums.SubscriptionStatus;
import com.firstclub.membership.exception.DuplicateActiveSubscriptionException;
import com.firstclub.membership.exception.InvalidSubscriptionStateException;
import com.firstclub.membership.exception.InvalidTierTransitionException;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.mapper.SubscriptionMapper;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.service.impl.SubscriptionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;
    @Mock
    private UserService userService;
    @Mock
    private PlanService planService;
    @Mock
    private TierService tierService;
    @Mock
    private SubscriptionMapper subscriptionMapper;

    private SubscriptionServiceImpl subscriptionService;

    private User user;
    private MembershipPlan plan;
    private MembershipTier silver;
    private MembershipTier gold;
    private MembershipTier platinum;

    @BeforeEach
    void setUp() {
        subscriptionService = new SubscriptionServiceImpl(subscriptionRepository, userService, planService, tierService, subscriptionMapper);

        user = User.builder().id(1L).name("Ada").email("ada@example.com").build();
        plan = MembershipPlan.builder().id(10L).planType(PlanType.MONTHLY).name("Monthly").active(true).build();
        silver = MembershipTier.builder().id(100L).code("SILVER").name("Silver").rank(1).active(true).build();
        gold = MembershipTier.builder().id(101L).code("GOLD").name("Gold").rank(2).active(true).build();
        platinum = MembershipTier.builder().id(102L).code("PLATINUM").name("Platinum").rank(3).active(true).build();

        // These tests assert against the persisted entity (via the save() captor), not the
        // mapped DTO, so a minimal stub response is enough to satisfy the mapper collaborator.
        SubscriptionResponse stubResponse = SubscriptionResponse.builder()
                .id(500L)
                .userId(1L)
                .status(SubscriptionStatus.ACTIVE)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(30))
                .daysRemaining(30)
                .version(0L)
                .build();
        // lenient(): only exercised by the happy-path tests, not the ones that short-circuit on
        // a validation error before reaching the response-mapping step.
        lenient().when(subscriptionMapper.toResponse(any(Subscription.class), any())).thenReturn(stubResponse);
        lenient().when(tierService.getTierBenefits(anyLong())).thenReturn(List.of());
    }

    @Test
    void subscribe_createsActiveSubscriptionWithComputedEndDate() {
        when(userService.getUserEntityOrThrow(1L)).thenReturn(user);
        when(planService.getPlanEntityOrThrow(10L)).thenReturn(plan);
        when(tierService.getTierEntityOrThrow(100L)).thenReturn(silver);
        when(subscriptionRepository.findByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE)).thenReturn(Optional.empty());
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.subscribe(new SubscribeRequest(1L, 10L, 100L));

        ArgumentCaptor<Subscription> captor = ArgumentCaptor.forClass(Subscription.class);
        verify(subscriptionRepository).save(captor.capture());
        Subscription saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(saved.getTier()).isEqualTo(silver);
        assertThat(saved.getStartDate()).isEqualTo(LocalDate.now());
        assertThat(saved.getEndDate()).isEqualTo(LocalDate.now().plusDays(30));
    }

    @Test
    void subscribe_rejectsWhenUserAlreadyHasActiveSubscription() {
        when(userService.getUserEntityOrThrow(1L)).thenReturn(user);
        when(planService.getPlanEntityOrThrow(10L)).thenReturn(plan);
        when(tierService.getTierEntityOrThrow(100L)).thenReturn(silver);
        when(subscriptionRepository.findByUserIdAndStatus(1L, SubscriptionStatus.ACTIVE))
                .thenReturn(Optional.of(mock(Subscription.class)));

        assertThatThrownBy(() -> subscriptionService.subscribe(new SubscribeRequest(1L, 10L, 100L)))
                .isInstanceOf(DuplicateActiveSubscriptionException.class);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void upgradeTier_movesToHigherRankedTier() {
        Subscription subscription = activeSubscription(silver);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));
        when(tierService.getTierEntityOrThrow(101L)).thenReturn(gold);
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.upgradeTier(500L, 101L);

        assertThat(subscription.getTier()).isEqualTo(gold);
    }

    @Test
    void upgradeTier_rejectsTargetThatIsNotHigherRanked() {
        Subscription subscription = activeSubscription(gold);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));
        when(tierService.getTierEntityOrThrow(100L)).thenReturn(silver);

        assertThatThrownBy(() -> subscriptionService.upgradeTier(500L, 100L))
                .isInstanceOf(InvalidTierTransitionException.class);

        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void downgradeTier_rejectsTargetThatIsNotLowerRanked() {
        Subscription subscription = activeSubscription(silver);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));
        when(tierService.getTierEntityOrThrow(102L)).thenReturn(platinum);

        assertThatThrownBy(() -> subscriptionService.downgradeTier(500L, 102L))
                .isInstanceOf(InvalidTierTransitionException.class);
    }

    @Test
    void changeTier_rejectsWhenSubscriptionIsNotActive() {
        Subscription subscription = activeSubscription(silver);
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));

        assertThatThrownBy(() -> subscriptionService.upgradeTier(500L, 101L))
                .isInstanceOf(InvalidSubscriptionStateException.class);
    }

    @Test
    void cancel_transitionsActiveSubscriptionToCancelled() {
        Subscription subscription = activeSubscription(silver);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.cancel(500L);

        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
    }

    @Test
    void cancel_rejectsAlreadyCancelledSubscription() {
        Subscription subscription = activeSubscription(silver);
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));

        assertThatThrownBy(() -> subscriptionService.cancel(500L))
                .isInstanceOf(InvalidSubscriptionStateException.class);
    }

    @Test
    void getById_lazilyExpiresSubscriptionPastEndDate() {
        Subscription subscription = activeSubscription(silver);
        subscription.setEndDate(LocalDate.now().minusDays(1));
        when(subscriptionRepository.findById(500L)).thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        subscriptionService.getById(500L);

        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.EXPIRED);
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void getById_throwsResourceNotFoundWhenMissing() {
        when(subscriptionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> subscriptionService.getById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Subscription activeSubscription(MembershipTier tier) {
        return Subscription.builder()
                .id(500L)
                .user(user)
                .plan(plan)
                .tier(tier)
                .status(SubscriptionStatus.ACTIVE)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(30))
                .version(0L)
                .build();
    }
}
