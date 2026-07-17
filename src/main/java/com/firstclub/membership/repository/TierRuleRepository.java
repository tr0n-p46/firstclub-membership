package com.firstclub.membership.repository;

import com.firstclub.membership.entity.TierRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TierRuleRepository extends JpaRepository<TierRule, Long> {

    List<TierRule> findByTierId(Long tierId);
}
