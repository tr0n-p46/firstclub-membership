package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

/** Raised when an operation targets a plan/tier that exists but has been deactivated. */
public class InactiveResourceException extends MembershipException {

    public InactiveResourceException(String resource, Object identifier) {
        super("%s %s is not active".formatted(resource, identifier), ErrorCode.VALIDATION_FAILED, HttpStatus.BAD_REQUEST);
    }
}
