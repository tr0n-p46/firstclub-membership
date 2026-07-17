package com.firstclub.membership.controller;

import com.firstclub.membership.dto.request.ChangeTierRequest;
import com.firstclub.membership.dto.request.SubscribeRequest;
import com.firstclub.membership.dto.response.ApiErrorResponse;
import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Subscriptions", description = "Subscribe, upgrade/downgrade tier, cancel, and track a membership")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @Operation(summary = "Subscribe to a plan + tier",
            description = "Creates a new ACTIVE subscription for a user. Fails with 409 if the user already has "
                    + "an active subscription (see the concurrency notes in the README for how the duplicate-active "
                    + "race is closed at the database level, not just checked in application code).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Subscription created",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed, or the plan/tier is inactive",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "userId/planId/tierId does not exist",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "User already has an active subscription",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<SubscriptionResponse> subscribe(@Valid @RequestBody SubscribeRequest request) {
        SubscriptionResponse response = subscriptionService.subscribe(request);
        return ResponseEntity.created(URI.create("/api/v1/subscriptions/" + response.id())).body(response);
    }

    @Operation(summary = "Get a subscription", description = "Also lazily transitions the subscription to EXPIRED "
            + "if it's past its endDate, so the returned status is always accurate as of now.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "404", description = "No subscription with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{subscriptionId}")
    public ResponseEntity<SubscriptionResponse> getSubscription(
            @Parameter(description = "Subscription id") @PathVariable Long subscriptionId) {
        return ResponseEntity.ok(subscriptionService.getById(subscriptionId));
    }

    @Operation(summary = "Move to a higher-ranked tier",
            description = "targetTierId must have a strictly higher rank than the subscription's current tier, "
                    + "otherwise this returns 400. Concurrent upgrade/downgrade/cancel calls on the same "
                    + "subscription are resolved via optimistic locking: a losing concurrent request gets 409, "
                    + "not a corrupted write.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tier updated",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "400", description = "targetTierId is not a higher rank than the current tier",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Subscription or target tier not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Subscription is not ACTIVE, or was modified concurrently",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/{subscriptionId}/upgrade", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SubscriptionResponse> upgrade(@PathVariable Long subscriptionId,
                                                          @Valid @RequestBody ChangeTierRequest request) {
        return ResponseEntity.ok(subscriptionService.upgradeTier(subscriptionId, request.targetTierId()));
    }

    @Operation(summary = "Move to a lower-ranked tier",
            description = "targetTierId must have a strictly lower rank than the subscription's current tier, "
                    + "otherwise this returns 400.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tier updated",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "400", description = "targetTierId is not a lower rank than the current tier",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Subscription or target tier not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Subscription is not ACTIVE, or was modified concurrently",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping(value = "/{subscriptionId}/downgrade", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SubscriptionResponse> downgrade(@PathVariable Long subscriptionId,
                                                            @Valid @RequestBody ChangeTierRequest request) {
        return ResponseEntity.ok(subscriptionService.downgradeTier(subscriptionId, request.targetTierId()));
    }

    /**
     * Modeled as PUT .../cancel rather than DELETE: cancelling doesn't remove the resource, it
     * transitions it to a terminal CANCELLED state that remains readable via GET, which DELETE's
     * semantics don't fit.
     */
    @Operation(summary = "Cancel a subscription",
            description = "Immediate cancellation (no grace period / period-end option in this API). "
                    + "The subscription remains readable afterwards in CANCELLED status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cancelled",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "404", description = "No subscription with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Subscription is already CANCELLED or EXPIRED",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{subscriptionId}/cancel")
    public ResponseEntity<SubscriptionResponse> cancel(@PathVariable Long subscriptionId) {
        return ResponseEntity.ok(subscriptionService.cancel(subscriptionId));
    }
}
