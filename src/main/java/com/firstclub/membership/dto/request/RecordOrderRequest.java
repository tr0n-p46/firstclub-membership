package com.firstclub.membership.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Stands in for a real checkout event. Feeds {@link com.firstclub.membership.entity.UserOrderStats},
 * which tier-evaluation rules read from.
 */
public record RecordOrderRequest(

        @NotNull(message = "orderValue is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "orderValue must be greater than 0")
        BigDecimal orderValue
) {
}
