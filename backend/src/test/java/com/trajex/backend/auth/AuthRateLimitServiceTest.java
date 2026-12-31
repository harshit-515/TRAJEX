package com.trajex.backend.auth;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRateLimitServiceTest {

    private AuthRateLimitService service;

    @BeforeEach
    void setUp() {
        service = new AuthRateLimitService();
    }

    // Test 1. Registration rate limit

    @Test
    void registrationShouldBeLimited() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 10; i++) {
            assertEquals(0L, service.register(ip));
        }

        assertTrue(service.register(ip) > 0);
    }

    // Test 2. Login email rate limit

    @Test
    void loginShouldBeLimitedByEmail() {

        String ip = "127.0.0.1";
        String email = "student@example.com";

        for (int i = 0; i < 10; i++) {
            assertEquals(0L, service.login(ip, email));
        }

        assertTrue(service.login(ip, email) > 0);
    }

    // Test 3. Login IP rate limit

    @Test
    void loginShouldBeLimitedByIp() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 30; i++) {

            assertEquals(
                    0L,
                    service.login(ip, "student" + i + "@example.com")
            );
        }

        assertTrue(
                service.login(ip, "another@example.com") > 0
        );
    }

    // Test 4. Forgot password email rate limit

    @Test
    void forgotPasswordShouldBeLimitedByEmail() {

        String ip = "127.0.0.1";
        String email = "student@example.com";

        for (int i = 0; i < 3; i++) {
            assertEquals(0L, service.forgotPassword(ip, email));
        }

        assertTrue(service.forgotPassword(ip, email) > 0);
    }

    // Test 5. Forgot password IP rate limit

    @Test
    void forgotPasswordShouldBeLimitedByIp() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 10; i++) {

            assertEquals(
                    0L,
                    service.forgotPassword(
                            ip,
                            "student" + i + "@example.com"
                    )
            );
        }

        assertTrue(
                service.forgotPassword(
                        ip,
                        "another@example.com"
                ) > 0
        );
    }

    // Test 6. Reset password rate limit

    @Test
    void resetPasswordShouldBeLimited() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 10; i++) {
            assertEquals(0L, service.resetPassword(ip));
        }

        assertTrue(service.resetPassword(ip) > 0);
    }

    // Test 7. Email normalization

    @Test
    void emailShouldBeCaseInsensitive() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 3; i++) {

            assertEquals(
                    0L,
                    service.forgotPassword(
                            ip,
                            "Student@Example.com"
                    )
            );
        }

        assertTrue(
                service.forgotPassword(
                        ip,
                        "student@example.com"
                ) > 0
        );
    }

    // Test 8. Independent endpoint limits

    @Test
    void endpointLimitsShouldBeIndependent() {

        String ip = "127.0.0.1";

        for (int i = 0; i < 10; i++) {
            service.register(ip);
        }

        assertTrue(service.register(ip) > 0);

        assertEquals(0L, service.resetPassword(ip));

        assertEquals(
                0L,
                service.login(ip, "student@example.com")
        );
    }

    // Test 9. Automatic window expiration

    @Test
    void rateLimitShouldExpireAutomatically() {

        AtomicLong clock = new AtomicLong(0);

        AuthRateLimitService.Window window =
                new AuthRateLimitService.Window(
                        3,
                        15,
                        clock::get
                );

        String key = "test";

        assertEquals(0L, window.take(key));
        assertEquals(0L, window.take(key));
        assertEquals(0L, window.take(key));

        assertEquals(900L, window.take(key));

        clock.addAndGet(
                TimeUnit.MINUTES.toNanos(15)
        );

        assertEquals(0L, window.take(key));
    }

    // Test 10. Concurrent request handling

    @Test
    void concurrentRequestsShouldRespectLimit() {

        AtomicLong clock = new AtomicLong(0);

        AuthRateLimitService.Window window =
                new AuthRateLimitService.Window(
                        3,
                        15,
                        clock::get
                );

        long allowedRequests = IntStream
                .range(0, 100)
                .parallel()
                .filter(i -> window.take("test") == 0)
                .count();

        assertEquals(3L, allowedRequests);
    }
}