package com.firstclub.membership.service;

import com.firstclub.membership.entity.UserOrderStats;

import java.math.BigDecimal;

public interface UserOrderStatsService {

    /** Simulates a checkout event, feeding the current month's rolling order stats. */
    void recordOrder(Long userId, BigDecimal orderValue);

    /** Returns the current month's stats for a user, or {@code null} if none recorded yet. */
    UserOrderStats getCurrentMonthStats(Long userId);
}
