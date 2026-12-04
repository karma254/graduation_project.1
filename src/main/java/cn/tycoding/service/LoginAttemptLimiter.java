package cn.tycoding.service;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Small, process-local throttle for password guesses from one client address. */
@Service
public class LoginAttemptLimiter {
    private static final int MAX_FAILURES = 10;
    private static final Duration WINDOW = Duration.ofMinutes(10);
    private final Map<String, FailureWindow> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptLimiter() {
        this(Clock.systemUTC());
    }

    LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean isBlocked(String address) {
        String key = key(address);
        FailureWindow window = failures.get(key);
        if (window == null) {
            return false;
        }
        if (!clock.instant().isBefore(window.started.plus(WINDOW))) {
            failures.remove(key, window);
            return false;
        }
        return window.count >= MAX_FAILURES;
    }

    public void recordFailure(String address) {
        Instant now = clock.instant();
        failures.compute(key(address), (key, current) -> {
            if (current == null || !now.isBefore(current.started.plus(WINDOW))) {
                return new FailureWindow(now, 1);
            }
            return new FailureWindow(current.started, Math.min(MAX_FAILURES, current.count + 1));
        });
        if (failures.size() > 10000) {
            failures.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().started.plus(WINDOW)));
        }
    }

    public void recordSuccess(String address) {
        failures.remove(key(address));
    }

    private String key(String address) {
        return address == null || address.isEmpty() ? "unknown" : address;
    }

    private static final class FailureWindow {
        private final Instant started;
        private final int count;

        private FailureWindow(Instant started, int count) {
            this.started = started;
            this.count = count;
        }
    }
}
