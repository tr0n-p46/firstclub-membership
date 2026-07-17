package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.TierResponse;
import com.firstclub.membership.entity.MembershipTier;
import com.firstclub.membership.entity.TierBenefit;

import java.util.List;

public interface TierService {

    List<TierResponse> getActiveTiers();

    /** Internal lookup used by other services (e.g. subscribing needs the tier entity). */
    MembershipTier getTierEntityOrThrow(Long tierId);

    List<TierBenefit> getTierBenefits(Long tierId);
}
