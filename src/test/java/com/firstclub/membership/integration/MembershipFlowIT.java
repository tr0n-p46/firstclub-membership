package com.firstclub.membership.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end walk through the core user journey: subscribe, track membership, earn a tier
 * through order activity, manually downgrade, and cancel.
 */
class MembershipFlowIT extends AbstractIntegrationTest {

    @Test
    void fullMembershipLifecycle() throws Exception {
        long userId = createUser("flow-" + System.nanoTime() + "@example.com");
        long quarterlyPlanId = findPlanIdByType("QUARTERLY");
        long silverTierId = findTierIdByCode("SILVER");
        long goldTierId = findTierIdByCode("GOLD");

        // 1. Subscribe (plan + tier).
        long subscriptionId = subscribe(userId, quarterlyPlanId, silverTierId);

        // 2. Track current membership and expiry.
        JsonNode membership = getJson("/api/v1/users/" + userId + "/membership");
        assertThat(membership.path("status").asText()).isEqualTo("ACTIVE");
        assertThat(membership.path("tier").path("code").asText()).isEqualTo("SILVER");
        assertThat(membership.path("daysRemaining").asLong()).isGreaterThan(0);

        // 3. Simulate enough order activity to earn Gold (seeded rule: 5+ orders this month).
        for (int i = 0; i < 6; i++) {
            ResponseEntity<Void> orderResponse = recordOrder(userId, BigDecimal.valueOf(500));
            assertThat(orderResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        }

        // 4. Auto-evaluation should upgrade to Gold based on that activity.
        ResponseEntity<String> evaluationResponse = evaluateTier(userId);
        assertThat(evaluationResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode evaluation = objectMapper.readTree(evaluationResponse.getBody());
        assertThat(evaluation.path("tierChanged").asBoolean()).isTrue();
        assertThat(evaluation.path("eligibleTierCode").asText()).isEqualTo("GOLD");
        assertThat(evaluation.path("subscription").path("tier").path("code").asText()).isEqualTo("GOLD");

        // 5. Manual downgrade is still available even after an earned upgrade.
        ResponseEntity<String> downgradeResponse = downgrade(subscriptionId, silverTierId);
        assertThat(downgradeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode downgraded = objectMapper.readTree(downgradeResponse.getBody());
        assertThat(downgraded.path("tier").path("code").asText()).isEqualTo("SILVER");

        // 6. Cancel.
        ResponseEntity<String> cancelResponse = cancel(subscriptionId);
        assertThat(cancelResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(cancelResponse.getBody()).path("status").asText()).isEqualTo("CANCELLED");

        // 7. No active membership remains for the user.
        ResponseEntity<String> afterCancel = restTemplate.getForEntity("/api/v1/users/" + userId + "/membership", String.class);
        assertThat(afterCancel.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void upgradeToLowerOrEqualRankIsRejected() throws Exception {
        long userId = createUser("invalid-transition-" + System.nanoTime() + "@example.com");
        long monthlyPlanId = findPlanIdByType("MONTHLY");
        long silverTierId = findTierIdByCode("SILVER");
        long goldTierId = findTierIdByCode("GOLD");

        long subscriptionId = subscribe(userId, monthlyPlanId, goldTierId);

        // Attempting to "upgrade" to a lower-ranked tier is a client error, not a valid transition.
        ResponseEntity<String> response = upgrade(subscriptionId, silverTierId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(objectMapper.readTree(response.getBody()).path("errorCode").asText()).isEqualTo("INVALID_TIER_TRANSITION");
    }
}
