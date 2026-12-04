package edu.ysu.officeque.policy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Brute-force protection: after MAX_FAILURES failed sign-ins an address is locked for LOCK_DURATION. */
public class LoginAttemptTracker {
    public static final int MAX_FAILURES = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private record State(int failures, Instant lockedUntil) { }

    private final Map<String, State> states = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptTracker(Clock clock) { this.clock = clock; }

    public boolean isLocked(String key) {
        State state = states.get(key);
        return state != null && state.lockedUntil() != null && clock.instant().isBefore(state.lockedUntil());
    }

    public long minutesRemaining(String key) {
        State state = states.get(key);
        if (state == null || state.lockedUntil() == null) return 0;
        long seconds = Duration.between(clock.instant(), state.lockedUntil()).getSeconds();
        return Math.max(1, (seconds + 59) / 60);
    }

    public void recordFailure(String key) {
        states.compute(key, (k, old) -> {
            int failures = (old == null || (old.lockedUntil() != null && !clock.instant().isBefore(old.lockedUntil())))
                    ? 1 : old.failures() + 1;
            Instant until = failures >= MAX_FAILURES ? clock.instant().plus(LOCK_DURATION) : null;
            return new State(failures, until);
        });
    }

    public void recordSuccess(String key) { states.remove(key); }

    public int failures(String key) {
        State state = states.get(key);
        return state == null ? 0 : state.failures();
    }
}
