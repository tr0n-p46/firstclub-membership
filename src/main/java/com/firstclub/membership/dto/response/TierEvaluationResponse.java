package com.firstclub.membership.dto.response;

import lombok.Builder;

import java.time.Instant;

/**
 * Result of running the configured {@code TierRule}s for a user against their current signals:
 * order count and value this month, and cohort. Auto-evaluation only ever upgrades; see {@link
 * com.firstclub.membership.service.TierEvaluationService} for why downgrade isn't part of the
 * automatic path.
 */
@Builder
public record TierEvaluationResponse(
        Long userId,
        String currentTierCode,
        String eligibleTierCode,
        boolean tierChanged,
        Instant evaluatedAt,
        SubscriptionResponse subscription
) {
}
