package com.trajex.backend.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100,
              message = "Full name must be between 2 and 100 characters")
        String fullName

) {

    public UpdateUserRequest {
        if (fullName != null) {
            fullName = fullName.strip();
        }
    }
}