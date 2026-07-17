package com.firstclub.membership.exception;

/**
 * Stable, machine-readable error codes returned in the API error body. Kept separate
 * from the HTTP status code so clients can branch on semantics ("DUPLICATE_ACTIVE_SUBSCRIPTION")
 * rather than parsing free-text messages.
 */
public enum ErrorCode {
    RESOURCE_NOT_FOUND,
    DUPLICATE_ACTIVE_SUBSCRIPTION,
    INVALID_TIER_TRANSITION,
    INVALID_SUBSCRIPTION_STATE,
    CONCURRENT_MODIFICATION,
    VALIDATION_FAILED,
    INTERNAL_ERROR
}
