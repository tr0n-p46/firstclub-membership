package com.firstclub.membership.mapper;

import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.entity.Subscription;
import com.firstclub.membership.entity.TierBenefit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SubscriptionMapper {

    private final PlanMapper planMapper;
    private final TierMapper tierMapper;

    public SubscriptionResponse toResponse(Subscription subscription, List<TierBenefit> tierBenefits) {
        long daysRemaining = Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), subscription.getEndDate()));

        return SubscriptionResponse.builder()
                .id(subscription.getId())
                .userId(subscription.getUser().getId())
                .plan(planMapper.toResponse(subscription.getPlan()))
                .tier(tierMapper.toResponse(subscription.getTier(), tierBenefits))
                .status(subscription.getStatus())
                .startDate(subscription.getStartDate())
                .endDate(subscription.getEndDate())
                .daysRemaining(daysRemaining)
                .version(subscription.getVersion())
                .build();
    }
}
