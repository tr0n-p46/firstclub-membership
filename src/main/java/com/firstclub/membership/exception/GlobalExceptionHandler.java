package com.firstclub.membership.exception;

import com.firstclub.membership.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

/**
 * Single translation point from exceptions to HTTP responses. Domain exceptions already know
 * their status and code (see {@link MembershipException}); this class handles everything else:
 * bean validation failures and the concurrency exceptions that surface from Hibernate and
 * Postgres, normalized into the same {@link ApiErrorResponse} shape.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MembershipException.class)
    public ResponseEntity<ApiErrorResponse> handleMembershipException(MembershipException ex, HttpServletRequest request) {
        log.warn("Domain error [{}]: {}", ex.getErrorCode(), ex.getMessage());
        return build(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiErrorResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return build(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Request validation failed", request, fieldErrors);
    }

    /**
     * Covers optimistic-lock conflicts on {@code Subscription} and {@code UserOrderStats}
     * updates: two writers, same row, stale version. The client's fix is the same either way:
     * re-fetch the resource and retry the action.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiErrorResponse> handleOptimisticLock(OptimisticLockingFailureException ex, HttpServletRequest request) {
        log.warn("Concurrent modification detected on {}: {}", request.getRequestURI(), ex.getMessage());
        return build(HttpStatus.CONFLICT, ErrorCode.CONCURRENT_MODIFICATION,
                "This resource was modified concurrently by another request. Please re-fetch and retry.", request, null);
    }

    /**
     * Backstop for the DB-level partial unique index on (user_id) WHERE status = 'ACTIVE'. The
     * service layer already checks for an existing active subscription before inserting, but
     * that check-then-insert has a race window under concurrency; the unique index is the actual
     * source of truth and this handler turns its violation into the same domain-shaped 409 the
     * service-level check would have produced had it won the race.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity violation on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_ACTIVE_SUBSCRIPTION,
                "This operation conflicts with an existing record (e.g. an active subscription already exists).",
                request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred.", request, null);
    }

    private ApiErrorResponse.FieldError toFieldError(FieldError error) {
        return ApiErrorResponse.FieldError.builder()
                .field(error.getField())
                .message(error.getDefaultMessage())
                .build();
    }

    private ResponseEntity<ApiErrorResponse> build(HttpStatus status, ErrorCode code, String message,
                                                     HttpServletRequest request,
                                                     List<ApiErrorResponse.FieldError> fieldErrors) {
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .errorCode(code)
                .message(message)
                .path(request.getRequestURI())
                .fieldErrors(fieldErrors)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
