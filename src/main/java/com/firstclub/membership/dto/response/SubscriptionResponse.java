package com.firstclub.membership.dto.response;

import com.firstclub.membership.entity.enums.SubscriptionStatus;
import lombok.Builder;

import java.time.LocalDate;

@Builder
public record SubscriptionResponse(
        Long id,
        Long userId,
        PlanResponse plan,
        TierResponse tier,
        SubscriptionStatus status,
        LocalDate startDate,
        LocalDate endDate,
        long daysRemaining,
        long version
) {
}
