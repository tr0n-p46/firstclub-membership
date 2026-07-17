package com.firstclub.membership.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the concurrency guarantees against the real API and a real Postgres instance, not a
 * mock: two requests racing to change the same subscription, and two requests racing to create
 * the same user's subscription.
 */
class SubscriptionConcurrencyIT extends AbstractIntegrationTest {

    @Test
    void concurrentUpgradeRequests_exactlyOneSucceeds() throws Exception {
        long userId = createUser("concurrent-upgrade-" + System.nanoTime() + "@example.com");
        long monthlyPlanId = findPlanIdByType("MONTHLY");
        long silverTierId = findTierIdByCode("SILVER");
        long goldTierId = findTierIdByCode("GOLD");

        long subscriptionId = subscribe(userId, monthlyPlanId, silverTierId);

        List<ResponseEntity<String>> results = runConcurrently(2, () -> upgrade(subscriptionId, goldTierId));

        long successCount = results.stream().filter(r -> r.getStatusCode() == HttpStatus.OK).count();
        long conflictCount = results.stream().filter(r -> r.getStatusCode() == HttpStatus.CONFLICT).count();

        assertThat(successCount).as("exactly one concurrent upgrade should win").isEqualTo(1);
        assertThat(conflictCount).as("the other should be rejected as a 409 conflict").isEqualTo(1);

        // The winning write is reflected exactly once: the subscription is at GOLD, not
        // double-applied or left inconsistent.
        JsonNode subscription = getJson("/api/v1/subscriptions/" + subscriptionId);
        assertThat(subscription.path("tier").path("code").asText()).isEqualTo("GOLD");
    }

    @Test
    void concurrentSubscribeRequests_onlyOneActiveSubscriptionIsCreated() throws Exception {
        long userId = createUser("concurrent-subscribe-" + System.nanoTime() + "@example.com");
        long monthlyPlanId = findPlanIdByType("MONTHLY");
        long silverTierId = findTierIdByCode("SILVER");

        List<ResponseEntity<String>> results = runConcurrently(2, () -> subscribeRaw(userId, monthlyPlanId, silverTierId));

        long createdCount = results.stream().filter(r -> r.getStatusCode() == HttpStatus.CREATED).count();
        long conflictCount = results.stream().filter(r -> r.getStatusCode() == HttpStatus.CONFLICT).count();

        assertThat(createdCount).as("exactly one concurrent subscribe should win").isEqualTo(1);
        assertThat(conflictCount).as("the other should be rejected as a duplicate-active-subscription conflict").isEqualTo(1);
    }

    private List<ResponseEntity<String>> runConcurrently(int threadCount, Callable<ResponseEntity<String>> action) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CyclicBarrier barrier = new CyclicBarrier(threadCount);
        try {
            List<Future<ResponseEntity<String>>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    barrier.await();
                    return action.call();
                }));
            }
            List<ResponseEntity<String>> results = new ArrayList<>();
            for (Future<ResponseEntity<String>> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            executor.shutdown();
        }
    }
}
