package com.firstclub.membership.entity;

import com.firstclub.membership.entity.enums.BenefitType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * Catalog entry for a benefit behaviour (free delivery, a discount, priority support, ...).
 * A {@link Benefit} is defined once and reused across tiers via {@link TierBenefit}, which is
 * where the per-tier configuration (discount %, delivery SLA, etc.) actually lives.
 */
@Entity
@Table(name = "benefits")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString
public class Benefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 40)
    private BenefitType type;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 255)
    private String description;
}
