package com.firstclub.membership.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

/**
 * Enables Spring Retry's {@code @Retryable} annotation, used narrowly: see {@code
 * UserOrderStatsServiceImpl#recordOrder}. Not applied to tier upgrade/downgrade; see the Javadoc
 * on {@code SubscriptionServiceImpl} for why retrying a tier change after a lost optimistic-lock
 * race isn't safe to do blindly. The transition that was valid when the request was made may no
 * longer be valid once a concurrent writer has already moved the row, so that case is surfaced
 * to the caller as a 409 instead.
 */
@Configuration
@EnableRetry
public class RetryConfig {
}
