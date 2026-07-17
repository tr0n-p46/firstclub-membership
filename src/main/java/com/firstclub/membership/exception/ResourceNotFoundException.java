package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends MembershipException {

    public ResourceNotFoundException(String resource, Object identifier) {
        super("%s not found for id: %s".formatted(resource, identifier), ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND);
    }
}
