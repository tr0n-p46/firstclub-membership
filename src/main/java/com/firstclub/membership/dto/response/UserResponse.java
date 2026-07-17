package com.firstclub.membership.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record UserResponse(
        Long id,
        String name,
        String email,
        String cohort,
        Instant createdAt
) {
}
