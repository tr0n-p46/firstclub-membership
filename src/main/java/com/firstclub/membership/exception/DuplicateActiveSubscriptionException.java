package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

public class DuplicateActiveSubscriptionException extends MembershipException {

    public DuplicateActiveSubscriptionException(Long userId) {
        super("User %d already has an active subscription".formatted(userId),
                ErrorCode.DUPLICATE_ACTIVE_SUBSCRIPTION, HttpStatus.CONFLICT);
    }
}
