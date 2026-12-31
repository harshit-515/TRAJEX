package com.trajex.backend.auth;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        value = "/api/auth",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class AuthController {

    // ==================================================
    // 1. Response message constants
    // ==================================================

    private static final String FORGOT_PASSWORD_MESSAGE =
            "If an account exists with this email, "
            + "a password reset token will be sent.";

    private static final String RESET_PASSWORD_MESSAGE =
            "Password reset successfully. "
            + "You can now log in with your new password.";

    private static final String RATE_LIMIT_MESSAGE =
            "Too many requests. Please try again later.";

    // ==================================================
    // 2. Dependencies
    // ==================================================

    private final AuthService authService;

    private final PasswordResetService passwordResetService;

    private final AuthRateLimitService authRateLimitService;

    // ==================================================
    // 3. Constructor
    // ==================================================

    public AuthController(
            AuthService authService,
            PasswordResetService passwordResetService,
            AuthRateLimitService authRateLimitService) {

        this.authService = authService;

        this.passwordResetService = passwordResetService;

        this.authRateLimitService = authRateLimitService;
    }

    // ==================================================
    // 4. Register user
    // POST /api/auth/register
    // ==================================================

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        String ip = httpRequest.getRemoteAddr();

        long retryAfter = authRateLimitService.register(ip);

        if (retryAfter > 0) {
            return tooManyRequests(retryAfter);
        }

        AuthResponse response = authService.register(
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==================================================
    // 5. Login user
    // POST /api/auth/login
    // ==================================================

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        String ip = httpRequest.getRemoteAddr();

        long retryAfter = authRateLimitService.login(
                ip,
                request.email()
        );

        if (retryAfter > 0) {
            return tooManyRequests(retryAfter);
        }

        AuthResponse response = authService.login(
                request
        );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    // ==================================================
    // 6. Forgot password
    // POST /api/auth/forgot-password
    // ==================================================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {

        String ip = httpRequest.getRemoteAddr();

        long retryAfter = authRateLimitService.forgotPassword(
                ip,
                request.email()
        );

        if (retryAfter > 0) {
            return tooManyRequests(retryAfter);
        }

        passwordResetService.forgotPassword(
                request.email()
        );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        Map.of(
                                "message",
                                FORGOT_PASSWORD_MESSAGE
                        )
                );
    }

    // ==================================================
    // 7. Reset password
    // POST /api/auth/reset-password
    // ==================================================

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {

        String ip = httpRequest.getRemoteAddr();

        long retryAfter = authRateLimitService.resetPassword(
                ip
        );

        if (retryAfter > 0) {
            return tooManyRequests(retryAfter);
        }

        passwordResetService.resetPassword(
                request.token(),
                request.newPassword()
        );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        Map.of(
                                "message",
                                RESET_PASSWORD_MESSAGE
                        )
                );
    }

    // ==================================================
    // 8. Rate limit exceeded response
    // ==================================================

    private ResponseEntity<Map<String, Object>> tooManyRequests(
            long retryAfterSeconds) {

        Map<String, Object> response = Map.of(
                "message",
                RATE_LIMIT_MESSAGE,
                "retryAfterSeconds",
                retryAfterSeconds
        );

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .header(
                        HttpHeaders.RETRY_AFTER,
                        Long.toString(retryAfterSeconds)
                )
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}