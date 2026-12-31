package com.trajex.backend.auth;

import jakarta.validation.constraints.Email;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email address")
        @Size(max = 254,
              message = "Email must not exceed 254 characters")
        String email

) {

    @Override
    public String toString() {
        return "ForgotPasswordRequest[email=REDACTED]";
    }
}