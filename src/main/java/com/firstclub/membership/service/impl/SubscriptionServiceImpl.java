package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.enums.SubscriptionStatus;
import com.firstclub.membership.exception.DuplicateActiveSubscriptionException;
import com.firstclub.membership.exception.InactiveResourceException;
import com.firstclub.membership.exception.InvalidSubscriptionStateException;
import com.firstclub.membership.exception.InvalidTierTransitionException;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.mapper.SubscriptionMapper;
import com.firstclub.membership.repository.SubscriptionRepository;
import com.firstclub.membership.service.PlanService;
import com.firstclub.membership.service.SubscriptionService;
import com.firstclub.membership.service.TierService;
import com.firstclub.membership.service.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Owns the {@link Subscription} lifecycle: subscribe, upgrade, downgrade, cancel, and the lazy
 * expiry check applied on every read/write. See the class-level Javadoc on {@link Subscription}
 * for the concurrency rationale (optimistic locking via {@code @Version}).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionServiceImpl.class);

    private final SubscriptionRepository subscriptionRepository;
    private final UserService userService;
    private final PlanService planService;
    private final TierService tierService;
    private final SubscriptionMapper subscriptionMapper;

    @Override
    public SubscriptionResponse subscribe(SubscribeRequest request) {
        User user = userService.getUserEntityOrThrow(request.userId());
        MembershipPlan plan = planService.getPlanEntityOrThrow(request.planId());
        MembershipTier tier = tierService.getTierEntityOrThrow(request.tierId());

        if (!plan.isActive()) {
            throw new InactiveResourceException("MembershipPlan", plan.getId());
        }
        if (!tier.isActive()) {
            throw new InactiveResourceException("MembershipTier", tier.getId());
        }

        // First line of defence: an application-level check. This has a TOCTOU race under
        // concurrent requests for the same user, closed by the unique index below; the check
        // just gives the common case a clean, immediate error instead of a constraint violation.
        subscriptionRepository.findByUserIdAndStatus(user.getId(), SubscriptionStatus.ACTIVE)
                .ifPresent(existing -> {
                    throw new DuplicateActiveSubscriptionException(user.getId());
                });

        LocalDate today = LocalDate.now();
        Subscription subscription = Subscription.builder()
                .user(user)
                .plan(plan)
                .tier(tier)
                .status(SubscriptionStatus.ACTIVE)
                .startDate(today)
                .endDate(today.plusDays(plan.getDurationInDays()))
                .build();

        // Second line of defence, and the real source of truth: a partial unique index on
        // subscriptions(user_id) WHERE status = 'ACTIVE' (see V1__init_schema.sql). If two
        // requests for the same user both pass the check above, the loser's insert fails this
        // constraint and surfaces as a DataIntegrityViolationException, mapped to the same 409.
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription created: subscriptionId={} userId={} plan={} tier={}",
                subscription.getId(), user.getId(), plan.getPlanType(), tier.getCode());

        return toResponse(subscription);
    }

    @Override
    public SubscriptionResponse upgradeTier(Long subscriptionId, Long targetTierId) {
        return changeTier(subscriptionId, targetTierId, Direction.UPGRADE);
    }

    @Override
    public SubscriptionResponse downgradeTier(Long subscriptionId, Long targetTierId) {
        return changeTier(subscriptionId, targetTierId, Direction.DOWNGRADE);
    }

    private SubscriptionResponse changeTier(Long subscriptionId, Long targetTierId, Direction direction) {
        Subscription subscription = loadWithLazyExpiry(subscriptionId);

        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new InvalidSubscriptionStateException(
                    "Cannot change the tier of a subscription in status %s".formatted(subscription.getStatus()));
        }

        MembershipTier targetTier = tierService.getTierEntityOrThrow(targetTierId);
        if (!targetTier.isActive()) {
            throw new InactiveResourceException("MembershipTier", targetTierId);
        }

        MembershipTier currentTier = subscription.getTier();
        direction.validate(currentTier, targetTier);

        subscription.setTier(targetTier);
        // Hibernate issues UPDATE ... WHERE id = ? AND version = ?. If a concurrent request
        // already moved this row's version on, zero rows match and Hibernate throws
        // OptimisticLockingFailureException, mapped to a 409 by the global handler. This covers
        // two upgrade requests, or an upgrade racing a cancel, with no manual locking code.
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription {} {}: subscriptionId={} {} -> {}",
                direction, "applied", subscription.getId(), currentTier.getCode(), targetTier.getCode());

        return toResponse(subscription);
    }

    @Override
    public SubscriptionResponse cancel(Long subscriptionId) {
        Subscription subscription = loadWithLazyExpiry(subscriptionId);

        if (subscription.getStatus() != SubscriptionStatus.ACTIVE) {
            throw new InvalidSubscriptionStateException(
                    "Subscription %d is already %s".formatted(subscriptionId, subscription.getStatus()));
        }

        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription = subscriptionRepository.save(subscription);

        log.info("Subscription cancelled: subscriptionId={}", subscription.getId());

        return toResponse(subscription);
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getById(Long subscriptionId) {
        return toResponse(loadWithLazyExpiry(subscriptionId));
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getActiveForUser(Long userId) {
        Subscription subscription = subscriptionRepository.findByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active subscription for user", userId));
        return toResponse(applyLazyExpiry(subscription));
    }

    private Subscription loadWithLazyExpiry(Long subscriptionId) {
        Subscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription", subscriptionId));
        return applyLazyExpiry(subscription);
    }

    /**
     * There is no renewal flow in scope, so expiry is tracked passively: a subscription past its
     * {@code endDate} is lazily flipped from ACTIVE to EXPIRED the next time it's touched, rather
     * than via a scheduled job (avoids introducing a scheduler for a requirement that only asks
     * to "track current membership and expiry").
     */
    private Subscription applyLazyExpiry(Subscription subscription) {
        if (subscription.isExpired(LocalDate.now())) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
            subscription = subscriptionRepository.save(subscription);
            log.info("Subscription expired: subscriptionId={}", subscription.getId());
        }
        return subscription;
    }

    private SubscriptionResponse toResponse(Subscription subscription) {
        return subscriptionMapper.toResponse(subscription, tierService.getTierBenefits(subscription.getTier().getId()));
    }

    private enum Direction {
        UPGRADE {
            @Override
            void validate(MembershipTier current, MembershipTier target) {
                if (target.getRank() <= current.getRank()) {
                    throw new InvalidTierTransitionException(
                            "Target tier '%s' (rank %d) is not higher than current tier '%s' (rank %d); use downgrade instead"
                                    .formatted(target.getCode(), target.getRank(), current.getCode(), current.getRank()));
                }
            }
        },
        DOWNGRADE {
            @Override
            void validate(MembershipTier current, MembershipTier target) {
                if (target.getRank() >= current.getRank()) {
                    throw new InvalidTierTransitionException(
                            "Target tier '%s' (rank %d) is not lower than current tier '%s' (rank %d); use upgrade instead"
                                    .formatted(target.getCode(), target.getRank(), current.getCode(), current.getRank()));
                }
            }
        };

        abstract void validate(MembershipTier current, MembershipTier target);
    }
}
