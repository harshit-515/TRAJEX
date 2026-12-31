package com.trajex.backend.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import com.trajex.backend.auth.AuthService;
import com.trajex.backend.auth.LoginRequest;
import com.trajex.backend.auth.PasswordResetService;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class JwtInvalidationIntegrationTest {

    // ==================================================
    // 1. Test constants
    // ==================================================

    private static final String OLD_PASSWORD =
            "TrajexTestOldPassword2026!";

    private static final String NEW_PASSWORD =
            "TrajexTestNewPassword2026!";

    private static final String PROFILE_ENDPOINT =
            "/api/users/me";

    // ==================================================
    // 2. Dependencies
    // ==================================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private AuthService authService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    // ==================================================
    // 3. Test account
    // ==================================================

    private User testUser;

    @BeforeEach
    void setUp() {

        testUser = createTestUser();
    }

    // ==================================================
    // 4. Create temporary test user
    // ==================================================

    private User createTestUser() {

        String email =
                "jwt-test-" + UUID.randomUUID() + "@example.com";

        User user = new User(
                "TRAJEX Test Student",
                email,
                passwordEncoder.encode(OLD_PASSWORD)
        );

        return userRepository.saveAndFlush(user);
    }

    // ==================================================
    // 5. Create temporary password reset token
    // ==================================================

    private String createResetToken(Long userId)
            throws Exception {

        byte[] bytes = new byte[32];

        new SecureRandom().nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        byte[] digest = MessageDigest
                .getInstance("SHA-256")
                .digest(
                        token.getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        String hash = HexFormat.of().formatHex(digest);

        int inserted = jdbc.update("""
                INSERT INTO password_reset_tokens
                (
                    user_id,
                    token_hash,
                    created_at,
                    expires_at
                )
                VALUES (
                    ?,
                    ?,
                    clock_timestamp(),
                    clock_timestamp() + INTERVAL '15 minutes'
                )
                """,
                userId,
                hash
        );

        assertEquals(1, inserted);

        return token;
    }

    // ==================================================
    // 6. Perform password reset
    // ==================================================

    private void resetPassword() throws Exception {

        String token = createResetToken(
                testUser.getId()
        );

        passwordResetService.resetPassword(
                token,
                NEW_PASSWORD
        );

        entityManager.clear();
    }

    // ==================================================
    // 7. Retrieve current database token version
    // ==================================================

    private long getTokenVersion(Long userId) {

        Long version = jdbc.queryForObject(
                """
                SELECT token_version
                FROM users
                WHERE id = ?
                """,
                Long.class,
                userId
        );

        assertNotNull(version);

        return version;
    }

    // ==================================================
    // Test 1. JWT contains token version
    // ==================================================

    @Test
    void jwtShouldContainTokenVersion() {

        String token = jwtService.generateToken(testUser);

        Jwt decoded = jwtDecoder.decode(token);

        Number version = decoded.getClaim("tokenVersion");

        assertNotNull(version);

        assertEquals(
                testUser.getTokenVersion(),
                version.longValue()
        );

        assertEquals(
                testUser.getId().toString(),
                decoded.getSubject()
        );
    }

    // ==================================================
    // Test 2. Valid JWT accesses protected profile
    // ==================================================

    @Test
    void validJwtShouldAccessProfile() throws Exception {

        String token = jwtService.generateToken(testUser);

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + token
                        )
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 3. Password reset increments token version
    // ==================================================

    @Test
    void passwordResetShouldIncrementVersion()
            throws Exception {

        long before = getTokenVersion(
                testUser.getId()
        );

        resetPassword();

        long after = getTokenVersion(
                testUser.getId()
        );

        assertEquals(before + 1, after);
    }

    // ==================================================
    // Test 4. Old JWT rejected after password reset
    // ==================================================

    @Test
    void oldJwtShouldBeRejectedAfterReset()
            throws Exception {

        String oldToken = jwtService.generateToken(
                testUser
        );

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + oldToken
                        )
        )
        .andExpect(status().isOk());

        resetPassword();

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + oldToken
                        )
        )
        .andExpect(status().isUnauthorized());
    }

    // ==================================================
    // Test 5. New password generates valid JWT
    // ==================================================

    @Test
    void newPasswordShouldGenerateValidJwt()
            throws Exception {

        resetPassword();

        String newToken = authService.login(
                new LoginRequest(
                        testUser.getEmail(),
                        NEW_PASSWORD
                )
        ).accessToken();

        assertNotNull(newToken);

        Jwt decoded = jwtDecoder.decode(newToken);

        Number version = decoded.getClaim(
                "tokenVersion"
        );

        assertNotNull(version);

        assertEquals(
                getTokenVersion(testUser.getId()),
                version.longValue()
        );

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + newToken
                        )
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 6. Old password rejected after reset
    // ==================================================

    @Test
    void oldPasswordShouldBeRejected()
            throws Exception {

        resetPassword();

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> authService.login(
                                new LoginRequest(
                                        testUser.getEmail(),
                                        OLD_PASSWORD
                                )
                        )
                );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // Test 7. Other user sessions remain valid
    // ==================================================

    @Test
    void anotherUserJwtShouldRemainValid()
            throws Exception {

        User anotherUser = createTestUser();

        String anotherToken = jwtService.generateToken(
                anotherUser
        );

        long previousVersion = getTokenVersion(
                anotherUser.getId()
        );

        resetPassword();

        assertEquals(
                previousVersion,
                getTokenVersion(anotherUser.getId())
        );

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + anotherToken
                        )
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 8. Reset token cannot be reused
    // ==================================================

    @Test
    void resetTokenShouldNotBeReusable()
            throws Exception {

        String token = createResetToken(
                testUser.getId()
        );

        passwordResetService.resetPassword(
                token,
                NEW_PASSWORD
        );

        entityManager.clear();

        long versionAfterReset = getTokenVersion(
                testUser.getId()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> passwordResetService.resetPassword(
                                token,
                                NEW_PASSWORD
                        )
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(
                versionAfterReset,
                getTokenVersion(testUser.getId())
        );
    }
}