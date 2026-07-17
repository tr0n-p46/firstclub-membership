package com.firstclub.membership.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * A membership tier such as Silver, Gold, or Platinum. Modeled as a data row rather than a Java
 * enum, so a new tier can be added with an insert plus {@link TierBenefit} and {@link TierRule}
 * rows and no code change. {@code rank} defines the total order between tiers that
 * upgrade/downgrade direction and "next eligible tier" are computed from.
 */
@Entity
@Table(name = "membership_tiers")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString
public class MembershipTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Stable machine code, e.g. "SILVER". Used in seed data and API filters. */
    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    /** Total ordering across tiers; higher rank means a better tier. Column is tier_rank since rank is a SQL keyword. */
    @Column(name = "tier_rank", nullable = false, unique = true)
    private Integer rank;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
