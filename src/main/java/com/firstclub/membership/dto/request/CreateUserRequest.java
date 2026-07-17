package com.firstclub.membership.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * There is no auth or identity system in scope; this endpoint creates the users the membership
 * APIs operate against.
 */
public record CreateUserRequest(

        @NotBlank(message = "name is required")
        String name,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        String email,

        String cohort
) {
}
