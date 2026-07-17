package com.firstclub.membership.service;

import com.firstclub.membership.dto.response.TierEvaluationResponse;

public interface TierEvaluationService {

    /**
     * Evaluates the configured {@code TierRule}s for the user's current order stats/cohort and,
     * if a higher tier is now earned, applies the upgrade. Read {@link
     * com.firstclub.membership.service.impl.TierEvaluationServiceImpl} for the upgrade-only
     * rationale.
     */
    TierEvaluationResponse evaluate(Long userId);
}
