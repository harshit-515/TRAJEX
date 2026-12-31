package com.trajex.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtTokenVersionValidatorTest {

    // ==================================================
    // 1. Test dependencies
    // ==================================================

    private JdbcTemplate jdbc;

    private JwtTokenVersionValidator validator;

    // ==================================================
    // 2. Initialize before every test
    // ==================================================

    @BeforeEach
    void setUp() {

        jdbc = mock(JdbcTemplate.class);

        validator = new JwtTokenVersionValidator(jdbc);
    }

    // ==================================================
    // 3. Create test JWT
    // ==================================================

    private Jwt createJwt(
            String subject,
            Object tokenVersion) {

        Jwt.Builder builder = Jwt
                .withTokenValue("test-token")
                .header("alg", "HS256")
                .claim("role", "USER");

        if (subject != null) {

            builder.subject(subject);
        }

        if (tokenVersion != null) {

            builder.claim(
                    "tokenVersion",
                    tokenVersion
            );
        }

        return builder.build();
    }

    // ==================================================
    // 4. Mock database response
    // ==================================================

    private void mockDatabase(
            long userId,
            long tokenVersion,
            boolean valid) {

        when(
                jdbc.queryForObject(
                        anyString(),
                        eq(Boolean.class),
                        eq(userId),
                        eq(tokenVersion)
                )
        ).thenReturn(valid);
    }

    // ==================================================
    // 5. Verify rejected JWT
    // ==================================================

    private void assertInvalidToken(
            OAuth2TokenValidatorResult result) {

        assertTrue(result.hasErrors());

        assertEquals(
                "invalid_token",
                result.getErrors()
                        .iterator()
                        .next()
                        .getErrorCode()
        );
    }

    // ==================================================
    // Test 1. Valid token version
    // ==================================================

    @Test
    void validTokenVersionShouldBeAccepted() {

        Jwt jwt = createJwt("1", 0L);

        mockDatabase(1L, 0L, true);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertFalse(result.hasErrors());
    }

    // ==================================================
    // Test 2. Missing token version
    // ==================================================

    @Test
    void missingTokenVersionShouldBeRejected() {

        Jwt jwt = createJwt("1", null);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }

    // ==================================================
    // Test 3. Negative token version
    // ==================================================

    @Test
    void negativeTokenVersionShouldBeRejected() {

        Jwt jwt = createJwt("1", -1L);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }

    // ==================================================
    // Test 4. Incorrect token version data type
    // ==================================================

    @Test
    void stringTokenVersionShouldBeRejected() {

        Jwt jwt = createJwt("1", "0");

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }

    // ==================================================
    // Test 5. Missing JWT subject
    // ==================================================

    @Test
    void missingSubjectShouldBeRejected() {

        Jwt jwt = createJwt(null, 0L);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }

    // ==================================================
    // Test 6. Invalid JWT subject
    // ==================================================

    @Test
    void invalidSubjectShouldBeRejected() {

        Jwt jwt = createJwt("invalid-user", 0L);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }

    // ==================================================
    // Test 7. No matching active account
    // ==================================================

    @Test
    void noMatchingActiveAccountShouldBeRejected() {

        Jwt jwt = createJwt("2", 0L);

        mockDatabase(2L, 0L, false);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);
    }

    // ==================================================
    // Test 8. Updated token version
    // ==================================================

    @Test
    void updatedTokenVersionShouldBeAccepted() {

        Jwt jwt = createJwt("1", 2L);

        mockDatabase(1L, 2L, true);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertFalse(result.hasErrors());
    }

    // ==================================================
    // Test 9. Integer token version
    // ==================================================

    @Test
    void integerTokenVersionShouldBeAccepted() {

        Jwt jwt = createJwt("3", 1);

        mockDatabase(3L, 1L, true);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertFalse(result.hasErrors());
    }

    // ==================================================
    // Test 10. Invalid user ID
    // ==================================================

    @Test
    void zeroUserIdShouldBeRejected() {

        Jwt jwt = createJwt("0", 0L);

        OAuth2TokenValidatorResult result =
                validator.validate(jwt);

        assertInvalidToken(result);

        verifyNoInteractions(jdbc);
    }
}