package com.firstclub.membership.service.impl;

import com.firstclub.membership.dto.response.TierResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierBenefit;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.mapper.TierMapper;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.TierBenefitRepository;
import com.firstclub.membership.service.TierService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TierServiceImpl implements TierService {

    private final MembershipTierRepository tierRepository;
    private final TierBenefitRepository tierBenefitRepository;
    private final TierMapper tierMapper;

    /**
     * Cached: tiers/benefits are configuration, not transactional data, and there's no mutating
     * endpoint for them in this API. See {@link com.firstclub.membership.config.CacheConfig}.
     */
    @Override
    @Cacheable("tiers")
    public List<TierResponse> getActiveTiers() {
        return tierRepository.findByActiveTrueOrderByRankAsc().stream()
                .map(tier -> tierMapper.toResponse(tier, tierBenefitRepository.findByTierIdOrderByIdAsc(tier.getId())))
                .toList();
    }

    @Override
    public MembershipTier getTierEntityOrThrow(Long tierId) {
        return tierRepository.findById(tierId)
                .orElseThrow(() -> new ResourceNotFoundException("MembershipTier", tierId));
    }

    @Override
    public List<TierBenefit> getTierBenefits(Long tierId) {
        return tierBenefitRepository.findByTierIdOrderByIdAsc(tierId);
    }
}
