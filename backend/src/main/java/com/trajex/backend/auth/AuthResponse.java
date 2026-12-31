package com.trajex.backend.auth;

import com.trajex.backend.user.User;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(
        Long userId,
        String fullName,
        String email,
        User.Role role,
        String message,
        String accessToken,
        String tokenType,
        Long expiresIn
) {

    // ==================================================
    // 1. Token type
    // ==================================================

    private static final String TOKEN_TYPE = "Bearer";

    // ==================================================
    // 2. Registration success response
    // ==================================================

    public static AuthResponse registrationSuccess(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User must not be null"
            );
        }

        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "User registered successfully",
                null,
                null,
                null
        );
    }

    // ==================================================
    // 3. Login success response
    // ==================================================

    public static AuthResponse loginSuccess(
            User user,
            String accessToken,
            long expiresInSeconds) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User must not be null"
            );
        }

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Access token must not be empty"
            );
        }

        if (expiresInSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Token expiration must be greater than zero"
            );
        }

        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                "Login successful",
                accessToken,
                TOKEN_TYPE,
                expiresInSeconds
        );
    }

    // ==================================================
    // 4. Prevent sensitive information in toString()
    // ==================================================

    @Override
    public String toString() {

        return "AuthResponse[userId=" + userId
                + ", role=" + role
                + ", accessToken=REDACTED]";
    }
}