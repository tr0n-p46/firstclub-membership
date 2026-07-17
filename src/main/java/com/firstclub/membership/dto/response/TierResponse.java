package com.firstclub.membership.dto.response;

import lombok.Builder;

import java.util.List;

@Builder
public record TierResponse(
        Long id,
        String code,
        String name,
        int rank,
        List<BenefitResponse> benefits
) {
}
