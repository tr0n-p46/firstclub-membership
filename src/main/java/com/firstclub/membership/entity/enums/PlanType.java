package com.firstclub.membership.entity.enums;

/**
 * The billing cadences offered by the membership program. The problem statement fixes this
 * to exactly three options ("Users can choose from Monthly, Quarterly, and Yearly"), so unlike
 * tiers/benefits/rules (which are explicitly required to be configurable) this is modeled as a
 * closed enum rather than a database-driven catalog. Each cadence owns its own duration
 * calculation, which keeps that arithmetic out of the service layer.
 */
public enum PlanType {

    MONTHLY(30),
    QUARTERLY(90),
    YEARLY(365);

    private final int durationInDays;

    PlanType(int durationInDays) {
        this.durationInDays = durationInDays;
    }

    public int getDurationInDays() {
        return durationInDays;
    }
}
