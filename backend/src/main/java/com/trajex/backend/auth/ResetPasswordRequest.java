package com.trajex.backend.auth;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(

        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank(message = "Reset token is required")
        @Size(max = 256, message = "Invalid reset token")
        String token,

        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank(message = "New password is required")
        String newPassword

) {

    @JsonIgnore
    @AssertTrue(message = "Password must contain at least 15 characters")
    public boolean isPasswordMinimumLengthValid() {

        return newPassword == null ||
                newPassword.codePointCount(0, newPassword.length()) >= 15;
    }

    @JsonIgnore
    @AssertTrue(message = "Password must not exceed 72 UTF-8 bytes")
    public boolean isPasswordLengthValid() {

        return newPassword == null ||
                newPassword.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "ResetPasswordRequest[token=REDACTED, newPassword=REDACTED]";
    }
}