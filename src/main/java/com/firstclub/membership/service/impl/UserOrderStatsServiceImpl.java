package com.firstclub.membership.service.impl;

import com.firstclub.membership.entity.User;
import com.firstclub.membership.entity.UserOrderStats;
import com.firstclub.membership.repository.UserOrderStatsRepository;
import com.firstclub.membership.service.UserOrderStatsService;
import com.firstclub.membership.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class UserOrderStatsServiceImpl implements UserOrderStatsService {

    private final UserOrderStatsRepository userOrderStatsRepository;
    private final UserService userService;

    /**
     * Retries on a lost optimistic-lock race, unlike the subscription tier-change paths. Safe
     * here because a retry just re-reads the row and re-applies the same increment; no business
     * rule can be invalidated by a concurrent write in between, so retry-and-reapply always
     * converges to the correct total. See {@link com.firstclub.membership.config.RetryConfig}.
     * <p>
     * Not wrapped in a class or method-level {@code @Transactional}: each retry needs a fresh
     * transaction, and nesting {@code @Retryable} with {@code @Transactional} on the same proxied
     * method has ambiguous advice ordering, which could re-run a retry inside a transaction
     * Hibernate already marked rollback-only. Spring Data's own per-call transactions on {@code
     * findByUserIdAndYearMonth}/{@code save} keep each attempt's write atomic on its own.
     */
    @Override
    @Retryable(value = OptimisticLockingFailureException.class, maxAttempts = 3, backoff = @Backoff(delay = 25, multiplier = 2))
    public void recordOrder(Long userId, BigDecimal orderValue) {
        String yearMonth = UserOrderStats.currentYearMonth();
        UserOrderStats stats = userOrderStatsRepository.findByUserIdAndYearMonth(userId, yearMonth)
                .orElseGet(() -> newStatsRow(userId, yearMonth));

        stats.recordOrder(orderValue);
        userOrderStatsRepository.save(stats);
    }

    @Override
    @Transactional(readOnly = true)
    public UserOrderStats getCurrentMonthStats(Long userId) {
        return userOrderStatsRepository.findByUserIdAndYearMonth(userId, UserOrderStats.currentYearMonth())
                .orElse(null);
    }

    private UserOrderStats newStatsRow(Long userId, String yearMonth) {
        User user = userService.getUserEntityOrThrow(userId);
        return UserOrderStats.builder()
                .user(user)
                .yearMonth(yearMonth)
                .build();
    }
}
