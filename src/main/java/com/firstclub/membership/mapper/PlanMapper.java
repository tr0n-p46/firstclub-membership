package com.firstclub.membership.mapper;

import com.firstclub.membership.dto.response.PlanResponse;
import com.firstclub.membership.entity.MembershipPlan;
import org.springframework.stereotype.Component;

@Component
public class PlanMapper {

    public PlanResponse toResponse(MembershipPlan plan) {
        return PlanResponse.builder()
                .id(plan.getId())
                .planType(plan.getPlanType())
                .name(plan.getName())
                .price(plan.getPrice())
                .currency(plan.getCurrency())
                .durationInDays(plan.getDurationInDays())
                .build();
    }
}
