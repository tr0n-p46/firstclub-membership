package com.firstclub.membership.mapper;

import com.firstclub.membership.dto.response.BenefitResponse;
import com.firstclub.membership.dto.response.TierResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierBenefit;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Stateless, with no repository dependency: callers fetch the tier's configured benefits and
 * pass them in, keeping I/O in the service layer and this class easy to test.
 */
@Component
public class TierMapper {

    public TierResponse toResponse(MembershipTier tier, List<TierBenefit> tierBenefits) {
        List<BenefitResponse> benefits = tierBenefits.stream()
                .map(this::toBenefitResponse)
                .toList();

        return TierResponse.builder()
                .id(tier.getId())
                .code(tier.getCode())
                .name(tier.getName())
                .rank(tier.getRank())
                .benefits(benefits)
                .build();
    }

    private BenefitResponse toBenefitResponse(TierBenefit tierBenefit) {
        return BenefitResponse.builder()
                .type(tierBenefit.getBenefit().getType())
                .name(tierBenefit.getBenefit().getName())
                .description(tierBenefit.getBenefit().getDescription())
                .configValue(tierBenefit.getConfigValue())
                .build();
    }
}
