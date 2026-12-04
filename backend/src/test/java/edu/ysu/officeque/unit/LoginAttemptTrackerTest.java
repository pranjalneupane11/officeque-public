package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import edu.ysu.officeque.policy.LoginAttemptTracker;
import org.junit.jupiter.api.Test;

class LoginAttemptTrackerTest {
    /** Mutable test clock. */
    static final class TestClock extends Clock {
        Instant now = Instant.parse("2026-11-26T15:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void fourFailuresDoNotLock() {
        var t = new LoginAttemptTracker(new TestClock());
        for (int i = 0; i < 4; i++) t.recordFailure("a@student.ysu.edu");
        assertFalse(t.isLocked("a@student.ysu.edu"));
        assertEquals(4, t.failures("a@student.ysu.edu"));
    }

    @Test
    void fifthFailureLocksForFiveMinutesThenUnlocks() {
        var clock = new TestClock();
        var t = new LoginAttemptTracker(clock);
        for (int i = 0; i < 5; i++) t.recordFailure("b@student.ysu.edu");
        assertTrue(t.isLocked("b@student.ysu.edu"));
        assertEquals(5, t.minutesRemaining("b@student.ysu.edu"));
        clock.now = clock.now.plus(Duration.ofMinutes(5));
        assertFalse(t.isLocked("b@student.ysu.edu"));
    }

    @Test
    void successResetsCounter() {
        var t = new LoginAttemptTracker(new TestClock());
        t.recordFailure("c@student.ysu.edu");
        t.recordSuccess("c@student.ysu.edu");
        assertEquals(0, t.failures("c@student.ysu.edu"));
    }
}
