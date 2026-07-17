package com.firstclub.membership.dto.request;

import jakarta.validation.constraints.NotNull;

public record SubscribeRequest(

        @NotNull(message = "userId is required")
        Long userId,

        @NotNull(message = "planId is required")
        Long planId,

        @NotNull(message = "tierId is required")
        Long tierId
) {
}
