package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

/**
 * Raised when an action is requested against a subscription whose current status doesn't allow
 * it (e.g. cancelling an already-cancelled subscription).
 */
public class InvalidSubscriptionStateException extends MembershipException {

    public InvalidSubscriptionStateException(String message) {
        super(message, ErrorCode.INVALID_SUBSCRIPTION_STATE, HttpStatus.CONFLICT);
    }
}
