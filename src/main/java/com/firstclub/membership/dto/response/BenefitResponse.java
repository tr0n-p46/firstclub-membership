package com.firstclub.membership.dto.response;

import com.firstclub.membership.entity.enums.BenefitType;
import lombok.Builder;

@Builder
public record BenefitResponse(
        BenefitType type,
        String name,
        String description,
        String configValue
) {
}
