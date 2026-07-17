package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.response.PlanResponse;
import com.firstclub.membership.entity.MembershipPlan;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.mapper.PlanMapper;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.service.PlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanServiceImpl implements PlanService {

    private final MembershipPlanRepository planRepository;
    private final PlanMapper planMapper;

    /**
     * Cached: plan pricing/cadence is reference data with no mutating endpoint in this API, so
     * there's no invalidation case to handle. See {@link com.firstclub.membership.config.CacheConfig}.
     */
    @Override
    @Cacheable("plans")
    public List<PlanResponse> getActivePlans() {
        return planRepository.findByActiveTrue().stream()
                .map(planMapper::toResponse)
                .toList();
    }

    @Override
    public MembershipPlan getPlanEntityOrThrow(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("MembershipPlan", planId));
    }
}
