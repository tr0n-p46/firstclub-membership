package com.firstclub.membership.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

/**
 * Rolling order signals for a user, bucketed by calendar month, so that "total order value in a
 * month" is a natural read rather than a runtime aggregation over a full order history table.
 * A real checkout system is out of scope here; {@link
 * com.firstclub.membership.controller.UserController#recordOrder} is a stand-in endpoint that
 * feeds the signal this table holds.
 */
@Entity
@Table(name = "user_order_stats", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "year_month"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "user")
public class UserOrderStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** ISO "YYYY-MM" bucket, e.g. 2026-07. */
    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(name = "order_count", nullable = false)
    @Builder.Default
    private int orderCount = 0;

    @Column(name = "total_order_value", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalOrderValue = BigDecimal.ZERO;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (updatedAt == null) {
            updatedAt = Instant.now();
        }
    }

    public static String currentYearMonth() {
        return YearMonth.now().toString();
    }

    public void recordOrder(BigDecimal orderValue) {
        this.orderCount += 1;
        this.totalOrderValue = this.totalOrderValue.add(orderValue);
        this.updatedAt = Instant.now();
    }
}
