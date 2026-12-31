package com.trajex.backend.ai;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AiRateLimitService {

    private final AiConfig.AiProperties aiProperties;

    // ==================================================
    // Rate limiting configuration
    // ==================================================

    private static final Duration MINUTE_WINDOW =
            Duration.ofMinutes(1);

    private static final Duration DAILY_WINDOW =
            Duration.ofHours(24);

    private static final Duration CLEANUP_INTERVAL =
            Duration.ofMinutes(15);

    private final Map<Long, UserRequestHistory>
            requestHistory = new HashMap<>();

    private Instant lastCleanup = Instant.now();

    // ==================================================
    // Constructor injection
    // ==================================================

    public AiRateLimitService(
            AiConfig.AiProperties aiProperties) {

        this.aiProperties = aiProperties;
    }

    // ==================================================
    // 1. Check and consume request allowance
    // ==================================================

    public synchronized void checkRateLimit(
            Long userId) {

        if (userId == null || userId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        Instant now = Instant.now();

        cleanupExpiredUsers(now);

        UserRequestHistory history =
                requestHistory.computeIfAbsent(
                        userId,
                        id -> new UserRequestHistory()
                );

        removeExpiredRequests(
                history.minuteRequests,
                now.minus(MINUTE_WINDOW)
        );

        removeExpiredRequests(
                history.dailyRequests,
                now.minus(DAILY_WINDOW)
        );

        int minuteLimit = aiProperties
                .rateLimit()
                .requestsPerMinute();

        int dailyLimit = aiProperties
                .rateLimit()
                .requestsPerDay();

        // Check daily request limit

        long dailyRetry = calculateRetryAfter(
                history.dailyRequests,
                dailyLimit,
                DAILY_WINDOW,
                now
        );

        // Check minute request limit

        long minuteRetry = calculateRetryAfter(
                history.minuteRequests,
                minuteLimit,
                MINUTE_WINDOW,
                now
        );

        if (dailyRetry > 0) {

            throw new AiRateLimitException(
                    "Daily AI request limit reached. "
                            + "Please try again later.",
                    Math.max(dailyRetry, minuteRetry)
            );
        }

        if (minuteRetry > 0) {

            throw new AiRateLimitException(
                    "Too many AI requests. "
                            + "Please wait before trying again.",
                    minuteRetry
            );
        }

        // Record accepted request

        history.minuteRequests.addLast(now);

        history.dailyRequests.addLast(now);
    }

    // ==================================================
    // 2. Remove expired requests
    // ==================================================

    private void removeExpiredRequests(
            Deque<Instant> requests,
            Instant cutoff) {

        while (!requests.isEmpty()
                && !requests.getFirst().isAfter(cutoff)) {

            requests.removeFirst();
        }
    }

    // ==================================================
    // 3. Calculate retry time in seconds
    // ==================================================

    private long calculateRetryAfter(
            Deque<Instant> requests,
            int limit,
            Duration window,
            Instant now) {

        if (requests.size() < limit) {
            return 0;
        }

        Instant availableAt =
                requests.getFirst().plus(window);

        Duration remaining =
                Duration.between(now, availableAt);

        return Math.max(
                1L,
                (remaining.toMillis() + 999L) / 1000L
        );
    }

    // ==================================================
    // 4. Remove inactive users from memory
    // ==================================================

    private void cleanupExpiredUsers(
            Instant now) {

        if (now.isBefore(
                lastCleanup.plus(CLEANUP_INTERVAL)
        )) {

            return;
        }

        Instant cutoff =
                now.minus(DAILY_WINDOW);

        requestHistory.entrySet().removeIf(entry -> {

            UserRequestHistory history =
                    entry.getValue();

            return history.dailyRequests.isEmpty()
                    || !history.dailyRequests
                            .getLast()
                            .isAfter(cutoff);
        });

        lastCleanup = now;
    }

    // ==================================================
    // 5. Individual user request history
    // ==================================================

    private static final class UserRequestHistory {

        private final Deque<Instant> minuteRequests =
                new ArrayDeque<>();

        private final Deque<Instant> dailyRequests =
                new ArrayDeque<>();
    }

    // ==================================================
    // 6. Custom rate limit exception
    // ==================================================

    public static final class AiRateLimitException
            extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final long retryAfterSeconds;

        public AiRateLimitException(
                String message,
                long retryAfterSeconds) {

            super(message);

            this.retryAfterSeconds =
                    retryAfterSeconds;
        }

        public long getRetryAfterSeconds() {

            return retryAfterSeconds;
        }
    }
}