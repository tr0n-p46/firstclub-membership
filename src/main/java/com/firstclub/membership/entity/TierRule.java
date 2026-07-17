package com.firstclub.membership.entity;

import com.firstclub.membership.entity.enums.RuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * One eligibility criterion that qualifies a user for {@link #tier}. A tier may have several
 * rules attached (Gold might mean "10+ orders this month" or "cohort = STUDENT"); satisfying any
 * one of a tier's rules is sufficient. See {@link
 * com.firstclub.membership.service.TierEvaluationService} for the evaluation semantics. Adding a
 * new threshold, or a new rule on an existing tier, is a data-only change.
 */
@Entity
@Table(name = "tier_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "tier")
public class TierRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tier_id", nullable = false)
    private MembershipTier tier;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 40)
    private RuleType ruleType;

    /** Used by MIN_ORDER_COUNT / MIN_ORDER_VALUE rules. */
    @Column(name = "threshold_value", precision = 12, scale = 2)
    private BigDecimal thresholdValue;

    /** Used by COHORT_MATCH rules. */
    @Column(name = "cohort_value", length = 60)
    private String cohortValue;
}
