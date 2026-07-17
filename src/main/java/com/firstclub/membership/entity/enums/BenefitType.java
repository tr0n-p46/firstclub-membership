package com.firstclub.membership.entity.enums;

/**
 * The catalog of benefit behaviours the platform knows how to represent. Adding a brand-new
 * *behaviour* (e.g. "cashback") requires a new constant here; attaching an *existing* benefit
 * type to a tier, or changing its configured value (discount %, delivery SLA, etc.), is pure
 * data via {@code tier_benefits} and needs no code change at all.
 */
public enum BenefitType {
    FREE_DELIVERY,
    DISCOUNT_PERCENTAGE,
    EARLY_ACCESS,
    PRIORITY_SUPPORT,
    EXCLUSIVE_COUPON
}
