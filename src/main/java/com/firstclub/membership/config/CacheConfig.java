package com.firstclub.membership.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring's cache abstraction, backed by the default in-memory {@code ConcurrentMapCache}.
 * No Redis or Caffeine dependency is added; a single-instance deployment doesn't need a shared
 * cache. See the README for what a multi-instance deployment would need instead.
 * <p>
 * Only {@code plans} and {@code tiers} are cached (see {@code PlanServiceImpl} and {@code
 * TierServiceImpl}): both are read-heavy, rarely-changing reference data with no mutating
 * endpoint in this API. Per-user data such as subscriptions and order stats is never cached; it
 * changes on every write and there's no invalidation path here that would keep it correct.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
