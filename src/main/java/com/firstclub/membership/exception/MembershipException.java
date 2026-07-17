package com.firstclub.membership.exception;

import org.springframework.http.HttpStatus;

/**
 * Base type for all domain exceptions raised by this service. Each subtype carries the
 * {@link ErrorCode} and {@link HttpStatus} it should be translated to, so {@link
 * GlobalExceptionHandler} stays a thin, uniform mapping layer instead of a growing if/else chain.
 */
public abstract class MembershipException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus httpStatus;

    protected MembershipException(String message, ErrorCode errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
