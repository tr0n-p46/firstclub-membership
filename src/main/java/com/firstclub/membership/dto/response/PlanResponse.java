package com.firstclub.membership.dto.response;

import com.firstclub.membership.entity.enums.PlanType;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record PlanResponse(
        Long id,
        PlanType planType,
        String name,
        BigDecimal price,
        String currency,
        int durationInDays
) {
}
