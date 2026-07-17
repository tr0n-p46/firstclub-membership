package com.firstclub.membership.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.firstclub.membership.exception.ErrorCode;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error body returned by {@link com.firstclub.membership.exception.GlobalExceptionHandler}
 * for every failure path, so API consumers only ever parse one shape of error.
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        ErrorCode errorCode,
        String message,
        String path,
        List<FieldError> fieldErrors
) {
    @Builder
    public record FieldError(String field, String message) {
    }
}
