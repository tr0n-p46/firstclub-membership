package com.firstclub.membership.entity.enums;

import java.util.Set;

/**
 * Lifecycle states of a {@link com.firstclub.membership.entity.Subscription}, with the legal
 * transitions encoded alongside the states themselves. This is a deliberately lightweight
 * stand-in for the full State pattern: three states and two real transitions don't justify a
 * class hierarchy, but centralising "what can follow what" here (rather than scattering ad-hoc
 * if-checks through the service layer) keeps the rule in exactly one place and still gives every
 * caller a single {@link #canTransitionTo(SubscriptionStatus)} check to rely on.
 */
public enum SubscriptionStatus {
    ACTIVE,
    CANCELLED,
    EXPIRED;

    private static final Set<SubscriptionStatus> NO_FURTHER_TRANSITIONS = Set.of();

    public boolean canTransitionTo(SubscriptionStatus target) {
        return switch (this) {
            case ACTIVE -> target == CANCELLED || target == EXPIRED;
            case CANCELLED, EXPIRED -> NO_FURTHER_TRANSITIONS.contains(target);
        };
    }
}
