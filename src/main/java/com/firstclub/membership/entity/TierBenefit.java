package com.firstclub.membership.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Attaches a {@link Benefit} to a {@link MembershipTier} with a tier-specific configuration
 * value. This is the join row that makes benefits configurable: granting an existing benefit to
 * a tier, or changing its value (bumping Gold's discount from 10 to 15), is a row insert/update
 * with no deployment.
 *
 * {@code configValue} is a plain string interpreted per {@link
 * com.firstclub.membership.entity.enums.BenefitType} ("10" for a percentage, "true" for a
 * boolean flag, "24x7" for a support SLA) rather than a typed column, so new benefit types don't
 * require a schema migration.
 */
@Entity
@Table(name = "tier_benefits", uniqueConstraints = @UniqueConstraint(columnNames = {"tier_id", "benefit_id"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"tier", "benefit"})
public class TierBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tier_id", nullable = false)
    private MembershipTier tier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benefit_id", nullable = false)
    private Benefit benefit;

    @Column(name = "config_value", length = 255)
    private String configValue;
}
