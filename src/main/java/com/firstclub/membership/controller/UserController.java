package com.firstclub.membership.controller;

import com.firstclub.membership.dto.request.CreateUserRequest;
import com.firstclub.membership.dto.request.RecordOrderRequest;
import com.firstclub.membership.dto.response.ApiErrorResponse;
import com.firstclub.membership.dto.response.SubscriptionResponse;
import com.firstclub.membership.dto.response.TierEvaluationResponse;
import com.firstclub.membership.dto.response.UserResponse;
import com.firstclub.membership.service.SubscriptionService;
import com.firstclub.membership.service.TierEvaluationService;
import com.firstclub.membership.service.UserOrderStatsService;
import com.firstclub.membership.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Users, their current membership, and the order-activity signals tier evaluation reads from")
public class UserController {

    private final UserService userService;
    private final SubscriptionService subscriptionService;
    private final UserOrderStatsService userOrderStatsService;
    private final TierEvaluationService tierEvaluationService;

    @Operation(summary = "Create a user",
            description = "There is no auth/identity system in scope. This endpoint creates the users the "
                    + "membership APIs operate against.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation failed (e.g. invalid email)",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse response = userService.createUser(request);
        return ResponseEntity.created(URI.create("/api/v1/users/" + response.id())).body(response);
    }

    @Operation(summary = "Get a user")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found",
                    content = @Content(schema = @Schema(implementation = UserResponse.class))),
            @ApiResponse(responseCode = "404", description = "No user with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUser(@Parameter(description = "User id") @PathVariable Long userId) {
        return ResponseEntity.ok(userService.getUser(userId));
    }

    @Operation(summary = "Get the user's current active membership")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found",
                    content = @Content(schema = @Schema(implementation = SubscriptionResponse.class))),
            @ApiResponse(responseCode = "404", description = "User has no active subscription",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{userId}/membership")
    public ResponseEntity<SubscriptionResponse> getCurrentMembership(@PathVariable Long userId) {
        return ResponseEntity.ok(subscriptionService.getActiveForUser(userId));
    }

    /**
     * Stand-in for a checkout-journey webhook. A real order/checkout service is out of scope
     * here; this feeds the tier-evaluation criteria (order count and order value) so they can be
     * exercised end to end.
     */
    @Operation(summary = "Record an order for a user",
            description = "Stand-in for a real checkout/order system, which is out of scope here. Feeds the "
                    + "current calendar month's rolling order-count/order-value stats that "
                    + "MIN_ORDER_COUNT/MIN_ORDER_VALUE tier rules read. Retries automatically on a transient "
                    + "optimistic-lock conflict (see the README's Concurrency section).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Order recorded"),
            @ApiResponse(responseCode = "400", description = "orderValue missing or not positive",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No user with this id",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{userId}/orders")
    public ResponseEntity<Void> recordOrder(@PathVariable Long userId, @Valid @RequestBody RecordOrderRequest request) {
        userOrderStatsService.recordOrder(userId, request.orderValue());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Evaluate tier-eligibility criteria and auto-upgrade if earned",
            description = "Checks the user's current order stats/cohort against the configured TierRules for "
                    + "every tier ranked above their current one, and applies the highest tier whose rules are "
                    + "satisfied. Upgrade-only: never auto-downgrades (see README Design decisions).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Evaluated (tierChanged indicates whether an upgrade was applied)",
                    content = @Content(schema = @Schema(implementation = TierEvaluationResponse.class))),
            @ApiResponse(responseCode = "404", description = "User has no active subscription to evaluate",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping("/{userId}/tier-evaluation")
    public ResponseEntity<TierEvaluationResponse> evaluateTier(@PathVariable Long userId) {
        return ResponseEntity.ok(tierEvaluationService.evaluate(userId));
    }
}
