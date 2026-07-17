package com.firstclub.membership.repository;

import com.firstclub.membership.entity.UserOrderStats;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserOrderStatsRepository extends JpaRepository<UserOrderStats, Long> {

    Optional<UserOrderStats> findByUserIdAndYearMonth(Long userId, String yearMonth);
}
