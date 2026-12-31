package com.trajex.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PasswordResetService {

    // ==================================================
    // 1. Logger
    // ==================================================

    private static final Logger log =
            LoggerFactory.getLogger(PasswordResetService.class);

    // ==================================================
    // 2. Security constants
    // ==================================================

    private static final int TOKEN_BYTES = 32;

    private static final int MIN_PASSWORD_LENGTH = 15;

    private static final int MAX_PASSWORD_BYTES = 72;

    private static final int MAX_EMAIL_LENGTH = 254;

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("[A-Za-z0-9_-]{43}");

    // ==================================================
    // 3. Dependencies
    // ==================================================

    private final SecureRandom random = new SecureRandom();

    private final JdbcTemplate jdbc;

    private final TransactionTemplate transactions;

    private final PasswordEncoder encoder;

    private final EmailService emailService;

    private final TaskExecutor executor;

    private final long expirationSeconds;

    // ==================================================
    // 4. Constructor
    // ==================================================

    public PasswordResetService(
            JdbcTemplate jdbc,
            TransactionTemplate transactions,
            PasswordEncoder encoder,
            EmailService emailService,
            @Qualifier("applicationTaskExecutor")
            TaskExecutor executor,
            @Value("${app.password-reset.expiration}")
            long expirationSeconds) {

        if (expirationSeconds <= 0) {

            throw new IllegalArgumentException(
                    "Password reset expiration must be greater than zero"
            );
        }

        this.jdbc = jdbc;
        this.transactions = transactions;
        this.encoder = encoder;
        this.emailService = emailService;
        this.executor = executor;
        this.expirationSeconds = expirationSeconds;
    }

    // ==================================================
    // 5. Internal account record
    // ==================================================

    private record Account(Long id, String email) {

        @Override
        public String toString() {

            return "Account[id=" + id
                    + ", email=REDACTED]";
        }
    }

    // ==================================================
    // 6. Forgot password
    // ==================================================

    public void forgotPassword(String email) {

        if (email == null || email.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email is required"
            );
        }

        String address = email.strip();

        if (address.length() > MAX_EMAIL_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email must not exceed 254 characters"
            );
        }

        executor.execute(() -> {

            try {

                issueToken(address);

            } catch (RuntimeException ex) {

                log.error(
                        "Password reset request failed ({})",
                        ex.getClass().getSimpleName()
                );
            }
        });
    }

    // ==================================================
    // 7. Generate and store password reset token
    // ==================================================

    private void issueToken(String address) {

        byte[] bytes = new byte[TOKEN_BYTES];

        random.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        String hash = hashToken(token);

        String recipient = transactions.execute(status -> {

            // Find and lock the active user account

            List<Account> accounts = jdbc.query("""
                    SELECT id, email
                    FROM users
                    WHERE LOWER(email) = LOWER(?)
                    AND is_active = true
                    FOR UPDATE
                    """,
                    (rs, row) -> new Account(
                            rs.getLong("id"),
                            rs.getString("email")
                    ),
                    address
            );

            // Do not reveal account existence

            if (accounts.size() != 1) {
                return null;
            }

            Account account = accounts.get(0);

            // Invalidate previously issued reset tokens

            invalidateTokens(account.id());

            // Store only the hashed reset token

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
                        statement_timestamp(),
                        statement_timestamp()
                            + (? * INTERVAL '1 second')
                    )
                    """,
                    account.id(),
                    hash,
                    expirationSeconds
            );

            if (inserted != 1) {

                throw new IllegalStateException(
                        "Unable to create password reset token"
                );
            }

            return account.email();
        });

        // Send email after the token transaction completes

        if (recipient != null) {

            try {

                emailService.sendPasswordResetEmail(
                        recipient,
                        token
                );

            } catch (RuntimeException ex) {

                // Remove the unused token if sending fails

                jdbc.update("""
                        DELETE FROM password_reset_tokens
                        WHERE token_hash = ?
                        AND used_at IS NULL
                        """,
                        hash
                );

                throw ex;
            }
        }
    }

    // ==================================================
    // 8. Reset password
    // ==================================================

    public void resetPassword(
            String token,
            String newPassword) {

        // Validate reset token format

        if (token == null || token.isBlank()) {
            throw invalidToken();
        }

        String normalizedToken = token.strip();

        if (!TOKEN_PATTERN.matcher(normalizedToken).matches()) {
            throw invalidToken();
        }

        // Validate new password

        validateNewPassword(newPassword);

        // Hash the submitted reset token

        String hash = hashToken(normalizedToken);

        // Execute password reset as a single transaction

        transactions.executeWithoutResult(status -> {

            // Lock user first to maintain consistent lock order

            List<Long> users = jdbc.queryForList("""
                    SELECT u.id
                    FROM users u
                    JOIN password_reset_tokens t
                        ON t.user_id = u.id
                    WHERE t.token_hash = ?
                    AND t.used_at IS NULL
                    AND t.expires_at > clock_timestamp()
                    AND u.is_active = true
                    FOR UPDATE OF u
                    """,
                    Long.class,
                    hash
            );

            if (users.size() != 1) {
                throw invalidToken();
            }

            Long userId = users.get(0);

            // Atomically consume the reset token

            int claimed = jdbc.update("""
                    UPDATE password_reset_tokens
                    SET used_at = clock_timestamp()
                    WHERE user_id = ?
                    AND token_hash = ?
                    AND used_at IS NULL
                    AND expires_at > clock_timestamp()
                    """,
                    userId,
                    hash
            );

            if (claimed != 1) {
                throw invalidToken();
            }

            // Hash the new password using BCrypt

            String hashedPassword = encoder.encode(
                    newPassword
            );

            // Update the active user's password

            int updated = jdbc.update("""
                    UPDATE users
                    SET password_hash = ?,
                        token_version = token_version + 1,
                        updated_at = clock_timestamp()
                    WHERE id = ?
                    AND is_active = true
                    """,
                    hashedPassword,
                    userId
            );

            if (updated != 1) {

                throw new IllegalStateException(
                        "Unable to update user password"
                );
            }

            // Invalidate all remaining reset tokens

            invalidateTokens(userId);
        });
    }

    // ==================================================
    // 9. Validate new password
    // ==================================================

    private void validateNewPassword(String newPassword) {

        if (newPassword == null || newPassword.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password is required"
            );
        }

        int characterCount = newPassword.codePointCount(
                0,
                newPassword.length()
        );

        if (characterCount < MIN_PASSWORD_LENGTH) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 15 characters"
            );
        }

        int byteCount = newPassword
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (byteCount > MAX_PASSWORD_BYTES) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }
    }

    // ==================================================
    // 10. Invalidate previous password reset tokens
    // ==================================================

    private void invalidateTokens(Long userId) {

        jdbc.update("""
                UPDATE password_reset_tokens
                SET used_at = clock_timestamp()
                WHERE user_id = ?
                AND used_at IS NULL
                """,
                userId
        );
    }

    // ==================================================
    // 11. SHA-256 reset token hashing
    // ==================================================

    private String hashToken(String token) {

        try {

            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(
                            token.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "SHA-256 unavailable",
                    ex
            );
        }
    }

    // ==================================================
    // 12. Invalid or expired token exception
    // ==================================================

    private ResponseStatusException invalidToken() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired password reset token."
        );
    }
}