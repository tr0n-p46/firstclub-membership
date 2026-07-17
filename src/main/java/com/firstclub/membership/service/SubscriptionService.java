package com.firstclub.membership.service;

import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.SubscriptionResponse;

public interface SubscriptionService {

    SubscriptionResponse subscribe(SubscribeRequest request);

    SubscriptionResponse upgradeTier(Long subscriptionId, Long targetTierId);

    SubscriptionResponse downgradeTier(Long subscriptionId, Long targetTierId);

    SubscriptionResponse cancel(Long subscriptionId);

    SubscriptionResponse getById(Long subscriptionId);

    SubscriptionResponse getActiveForUser(Long userId);
}
