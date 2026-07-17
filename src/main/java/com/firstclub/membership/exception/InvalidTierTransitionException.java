package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

public class InvalidTierTransitionException extends MembershipException {

    public InvalidTierTransitionException(String message) {
        super(message, ErrorCode.INVALID_TIER_TRANSITION, HttpStatus.BAD_REQUEST);
    }
}
