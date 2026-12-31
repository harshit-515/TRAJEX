package com.trajex.backend.auth;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100,
              message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

                @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank(message = "Password is required")
        String password

) {

    @JsonIgnore
    @AssertTrue(message = "Password must contain at least 15 characters")
    public boolean isPasswordMinimumLengthValid() {

        return password == null ||
                password.codePointCount(0, password.length()) >= 15;
    }

    @JsonIgnore
    @AssertTrue(message = "Password must not exceed 72 UTF-8 bytes")
    public boolean isPasswordLengthValid() {

        return password == null ||
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
    @Override
    public String toString() {
        return "RegisterRequest[password=REDACTED]";
    }
}