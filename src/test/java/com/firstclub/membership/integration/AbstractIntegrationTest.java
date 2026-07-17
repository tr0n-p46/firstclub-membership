package com.firstclub.membership.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the full application against a real, throwaway Postgres container (Flyway migrations and
 * all) and exercises it purely through HTTP, the same way a real client or the "demo-able APIs"
 * requirement would. Shared across integration tests so each test class stays focused on the
 * scenario it's proving rather than HTTP/JSON plumbing.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    protected TestRestTemplate restTemplate;

    protected final ObjectMapper objectMapper = new ObjectMapper();

    protected long createUser(String email) throws Exception {
        return createUser(email, null);
    }

    protected long createUser(String email, String cohort) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("name", "Test User");
        body.put("email", email);
        body.put("cohort", cohort);
        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/users", body, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return objectMapper.readTree(response.getBody()).path("id").asLong();
    }

    protected ResponseEntity<String> subscribeRaw(long userId, long planId, long tierId) {
        Map<String, Object> body = Map.of("userId", userId, "planId", planId, "tierId", tierId);
        return restTemplate.postForEntity("/api/v1/subscriptions", body, String.class);
    }

    protected long subscribe(long userId, long planId, long tierId) throws Exception {
        ResponseEntity<String> response = subscribeRaw(userId, planId, tierId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return objectMapper.readTree(response.getBody()).path("id").asLong();
    }

    protected ResponseEntity<String> upgrade(long subscriptionId, long targetTierId) {
        return changeTier(subscriptionId, targetTierId, "upgrade");
    }

    protected ResponseEntity<String> downgrade(long subscriptionId, long targetTierId) {
        return changeTier(subscriptionId, targetTierId, "downgrade");
    }

    private ResponseEntity<String> changeTier(long subscriptionId, long targetTierId, String action) {
        return restTemplate.exchange(
                "/api/v1/subscriptions/" + subscriptionId + "/" + action,
                HttpMethod.PUT,
                new HttpEntity<>(Map.of("targetTierId", targetTierId)),
                String.class);
    }

    protected ResponseEntity<String> cancel(long subscriptionId) {
        return restTemplate.exchange(
                "/api/v1/subscriptions/" + subscriptionId + "/cancel",
                HttpMethod.PUT,
                HttpEntity.EMPTY,
                String.class);
    }

    protected ResponseEntity<Void> recordOrder(long userId, BigDecimal orderValue) {
        return restTemplate.postForEntity("/api/v1/users/" + userId + "/orders",
                Map.of("orderValue", orderValue), Void.class);
    }

    protected ResponseEntity<String> evaluateTier(long userId) {
        return restTemplate.postForEntity("/api/v1/users/" + userId + "/tier-evaluation", null, String.class);
    }

    protected long findPlanIdByType(String planType) throws Exception {
        JsonNode plans = getJson("/api/v1/plans");
        for (JsonNode plan : plans) {
            if (plan.path("planType").asText().equals(planType)) {
                return plan.path("id").asLong();
            }
        }
        throw new IllegalStateException("Seed plan not found: " + planType);
    }

    protected long findTierIdByCode(String code) throws Exception {
        JsonNode tiers = getJson("/api/v1/tiers");
        for (JsonNode tier : tiers) {
            if (tier.path("code").asText().equals(code)) {
                return tier.path("id").asLong();
            }
        }
        throw new IllegalStateException("Seed tier not found: " + code);
    }

    protected JsonNode getJson(String path) throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity(path, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }
}
