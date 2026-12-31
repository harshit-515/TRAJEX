package com.trajex.backend.auth;

import com.trajex.backend.security.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.content;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.header;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        AuthRateLimitService.class
})
class AuthRateLimitIntegrationTest {

    // ==================================================
    // 1. Test dependencies
    // ==================================================

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    // ==================================================
    // 2. Test endpoint constants
    // ==================================================

    private static final String REGISTER =
            "/api/auth/register";

    private static final String LOGIN =
            "/api/auth/login";

    private static final String FORGOT_PASSWORD =
            "/api/auth/forgot-password";

    private static final String RESET_PASSWORD =
            "/api/auth/reset-password";

    // ==================================================
    // 3. Registration request
    // ==================================================

    private String registrationBody(String email) {

        return """
                {
                    "fullName": "TRAJEX Test Student",
                    "email": "%s",
                    "password": "ExamplePassword2026!"
                }
                """.formatted(email);
    }

    // ==================================================
    // 4. Login request
    // ==================================================

    private String loginBody(String email) {

        return """
                {
                    "email": "%s",
                    "password": "ExamplePassword2026!"
                }
                """.formatted(email);
    }

    // ==================================================
    // 5. Forgot password request
    // ==================================================

    private String forgotPasswordBody(String email) {

        return """
                {
                    "email": "%s"
                }
                """.formatted(email);
    }

    // ==================================================
    // 6. Reset password request
    // ==================================================

    private String resetPasswordBody() {

        return """
                {
                    "token": "%s",
                    "newPassword": "ExampleNewPassword2026!"
                }
                """.formatted("A".repeat(43));
    }

    // ==================================================
    // 7. Perform an allowed request
    // ==================================================

    private void performAllowedRequest(
            String endpoint,
            String body,
            String ip,
            int expectedStatus) throws Exception {

        mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(request -> {

                            request.setRemoteAddr(ip);

                            return request;
                        })
        )
        .andExpect(status().is(expectedStatus));
    }

    // ==================================================
    // 8. Verify HTTP 429 response
    // ==================================================

    private void verifyRateLimit(
            String endpoint,
            String body,
            String ip,
            int maximumSeconds) throws Exception {

        clearInvocations(
                authService,
                passwordResetService
        );

        MvcResult result = mockMvc.perform(
                post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(request -> {

                            request.setRemoteAddr(ip);

                            return request;
                        })
        )
        .andExpect(status().isTooManyRequests())

        .andExpect(
                content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                )
        )

        .andExpect(
                header().exists(HttpHeaders.RETRY_AFTER)
        )

        .andExpect(
                header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
        )

        .andExpect(
                jsonPath("$.message").value(
                        "Too many requests. Please try again later."
                )
        )

        .andExpect(
                jsonPath("$.retryAfterSeconds").isNumber()
        )

        .andReturn();

        String retryAfter = result.getResponse()
                .getHeader(HttpHeaders.RETRY_AFTER);

        assertNotNull(retryAfter);

        long seconds = Long.parseLong(retryAfter);

        assertTrue(seconds > 0);

        assertTrue(seconds <= maximumSeconds);

        jsonPath("$.retryAfterSeconds")
                .value((int) seconds)
                .match(result);

        verifyNoInteractions(
                authService,
                passwordResetService
        );
    }

    // ==================================================
    // Test 1. Registration IP rate limiting
    // ==================================================

    @Test
    void registrationShouldReturn429() throws Exception {

        String ip = "192.0.2.1";

        String body = registrationBody(
                "register@example.com"
        );

        for (int i = 0; i < 10; i++) {

            performAllowedRequest(
                    REGISTER,
                    body,
                    ip,
                    201
            );
        }

        verifyRateLimit(
                REGISTER,
                body,
                ip,
                900
        );
    }

    // ==================================================
    // Test 2. Login email rate limiting
    // ==================================================

    @Test
    void loginEmailShouldReturn429() throws Exception {

        String ip = "192.0.2.2";

        String body = loginBody(
                "login-email@example.com"
        );

        for (int i = 0; i < 10; i++) {

            performAllowedRequest(
                    LOGIN,
                    body,
                    ip,
                    200
            );
        }

        verifyRateLimit(
                LOGIN,
                body,
                ip,
                300
        );
    }

    // ==================================================
    // Test 3. Login IP rate limiting
    // ==================================================

    @Test
    void loginIpShouldReturn429() throws Exception {

        String ip = "192.0.2.3";

        for (int i = 0; i < 30; i++) {

            String body = loginBody(
                    "login-ip-" + i + "@example.com"
            );

            performAllowedRequest(
                    LOGIN,
                    body,
                    ip,
                    200
            );
        }

        verifyRateLimit(
                LOGIN,
                loginBody("login-ip-final@example.com"),
                ip,
                300
        );
    }

    // ==================================================
    // Test 4. Forgot password email rate limiting
    // ==================================================

    @Test
    void forgotPasswordEmailShouldReturn429()
            throws Exception {

        String ip = "192.0.2.4";

        String body = forgotPasswordBody(
                "forgot-email@example.com"
        );

        for (int i = 0; i < 3; i++) {

            performAllowedRequest(
                    FORGOT_PASSWORD,
                    body,
                    ip,
                    200
            );
        }

        verifyRateLimit(
                FORGOT_PASSWORD,
                body,
                ip,
                900
        );
    }

    // ==================================================
    // Test 5. Forgot password IP rate limiting
    // ==================================================

    @Test
    void forgotPasswordIpShouldReturn429()
            throws Exception {

        String ip = "192.0.2.5";

        for (int i = 0; i < 10; i++) {

            String body = forgotPasswordBody(
                    "forgot-ip-" + i + "@example.com"
            );

            performAllowedRequest(
                    FORGOT_PASSWORD,
                    body,
                    ip,
                    200
            );
        }

        verifyRateLimit(
                FORGOT_PASSWORD,
                forgotPasswordBody(
                        "forgot-ip-final@example.com"
                ),
                ip,
                900
        );
    }

    // ==================================================
    // Test 6. Reset password IP rate limiting
    // ==================================================

    @Test
    void resetPasswordShouldReturn429()
            throws Exception {

        String ip = "192.0.2.6";

        String body = resetPasswordBody();

        for (int i = 0; i < 10; i++) {

            performAllowedRequest(
                    RESET_PASSWORD,
                    body,
                    ip,
                    200
            );
        }

        verifyRateLimit(
                RESET_PASSWORD,
                body,
                ip,
                900
        );
    }

    // ==================================================
    // Test 7. Invalid request validation
    // ==================================================

    @Test
    void invalidRequestShouldReturn400()
            throws Exception {

        String body = """
                {
                    "email": "",
                    "password": ""
                }
                """;

        mockMvc.perform(
                post(LOGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(
                authService,
                passwordResetService
        );
    }

    // ==================================================
    // Test 8. Independent endpoint rate limits
    // ==================================================

    @Test
    void endpointLimitsShouldRemainIndependent()
            throws Exception {

        String ip = "192.0.2.8";

        String body = registrationBody(
                "independent@example.com"
        );

        for (int i = 0; i < 10; i++) {

            performAllowedRequest(
                    REGISTER,
                    body,
                    ip,
                    201
            );
        }

        verifyRateLimit(
                REGISTER,
                body,
                ip,
                900
        );

        performAllowedRequest(
                LOGIN,
                loginBody("independent@example.com"),
                ip,
                200
        );

        performAllowedRequest(
                FORGOT_PASSWORD,
                forgotPasswordBody(
                        "independent@example.com"
                ),
                ip,
                200
        );

        performAllowedRequest(
                RESET_PASSWORD,
                resetPasswordBody(),
                ip,
                200
        );
    }
}