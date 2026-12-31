package com.trajex.backend.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record UpdateTargetRoleRequest(

        @NotNull(message = "Target job role ID is required")
        @Positive(message = "Target job role ID must be positive")
        Long jobRoleId

) {
}