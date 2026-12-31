package com.trajex.backend.auth;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import org.springframework.stereotype.Service;

@Service
public class AuthRateLimitService {

    private final Window registerIp = new Window(10, 15);
    private final Window loginIp = new Window(30, 5);
    private final Window loginEmail = new Window(10, 5);
    private final Window forgotIp = new Window(10, 15);
    private final Window forgotEmail = new Window(3, 15);
    private final Window resetIp = new Window(10, 15);

    public long register(String ip) {
        return registerIp.take(ip);
    }

    public long login(String ip, String email) {
        long wait = loginIp.take(ip);
        return wait > 0 ? wait : loginEmail.take(normalize(email));
    }

    public long forgotPassword(String ip, String email) {
        long wait = forgotIp.take(ip);
        return wait > 0 ? wait : forgotEmail.take(normalize(email));
    }

    public long resetPassword(String ip) {
        return resetIp.take(ip);
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    static final class Window {

        private static final int MAX_KEYS = 10_000;
        private static final long SECOND = TimeUnit.SECONDS.toNanos(1);

        private final int limit;
        private final long duration;
        private final LongSupplier clock;
        private final LinkedHashMap<String, Counter> entries = new LinkedHashMap<>();

        private record Counter(long start, int count) {}

        Window(int limit, int minutes) {
            this(limit, minutes, System::nanoTime);
        }

        Window(int limit, int minutes, LongSupplier clock) {
            this.limit = limit;
            this.duration = TimeUnit.MINUTES.toNanos(minutes);
            this.clock = clock;
        }

        // Return zero if allowed, otherwise seconds until retry.
        synchronized long take(String key) {
            long now = clock.getAsLong();

            while (!entries.isEmpty()) {
                Counter oldest = entries.firstEntry().getValue();
                if (now - oldest.start() < duration) {
                    break;
                }
                entries.pollFirstEntry();
            }

            Counter current = entries.get(key);
            if (current == null) {
                if (entries.size() >= MAX_KEYS) {
                    return remaining(entries.firstEntry().getValue(), now);
                }
                entries.put(key, new Counter(now, 1));
                return 0;
            }

            if (current.count() >= limit) {
                return remaining(current, now);
            }

            entries.put(key, new Counter(current.start(), current.count() + 1));
            return 0;
        }

        private long remaining(Counter counter, long now) {
            long left = duration - (now - counter.start());
            return (left + SECOND - 1) / SECOND;
        }
    }
}