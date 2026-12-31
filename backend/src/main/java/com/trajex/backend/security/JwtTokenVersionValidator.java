package com.trajex.backend.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenVersionValidator
        implements OAuth2TokenValidator<Jwt> {

    // ==================================================
    // 1. Generic authentication error
    // ==================================================

    private static final OAuth2Error INVALID_TOKEN =
            new OAuth2Error(
                    "invalid_token",
                    "Invalid or expired access token.",
                    null
            );

    // ==================================================
    // 2. Database dependency
    // ==================================================

    private final JdbcTemplate jdbc;

    // ==================================================
    // 3. Constructor
    // ==================================================

    public JwtTokenVersionValidator(JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    // ==================================================
    // 4. Validate JWT token version
    // ==================================================

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        String subject = jwt.getSubject();

        if (subject == null || subject.isBlank()) {

            return invalidToken();
        }

        long userId;

        try {

            userId = Long.parseLong(subject);

        } catch (NumberFormatException ex) {

            return invalidToken();
        }

        if (userId <= 0) {

            return invalidToken();
        }

        Object versionClaim = jwt.getClaims()
                .get("tokenVersion");

        // Accept only integer token versions

        if (!(versionClaim instanceof Long)
                && !(versionClaim instanceof Integer)) {

            return invalidToken();
        }

        long tokenVersion =
                ((Number) versionClaim).longValue();

        if (tokenVersion < 0) {

            return invalidToken();
        }

        // Check active account and current token version

        Boolean valid = jdbc.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM users
                    WHERE id = ?
                    AND is_active = true
                    AND token_version = ?
                )
                """,
                Boolean.class,
                userId,
                tokenVersion
        );

        if (!Boolean.TRUE.equals(valid)) {

            return invalidToken();
        }

        return OAuth2TokenValidatorResult.success();
    }

    // ==================================================
    // 5. Invalid token response
    // ==================================================

    private OAuth2TokenValidatorResult invalidToken() {

        return OAuth2TokenValidatorResult.failure(
                INVALID_TOKEN
        );
    }
}