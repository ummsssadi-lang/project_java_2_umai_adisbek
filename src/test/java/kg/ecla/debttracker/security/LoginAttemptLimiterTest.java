package kg.ecla.debttracker.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginAttemptLimiterTest {

    /** A clock we can move forward by hand. */
    private static final class FakeClock extends Clock {
        private Instant now = Instant.parse("2026-12-21T12:00:00Z");

        void advance(Duration d) { now = now.plus(d); }
        @Override public Instant instant() { return now; }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
    }

    @Test
    void fourFailuresDoNotLock() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new FakeClock());
        for (int i = 0; i < 4; i++) {
            limiter.fail();
        }
        assertFalse(limiter.isLocked());
    }

    @Test
    void fifthFailureLocksFor30Seconds() {
        FakeClock clock = new FakeClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);
        for (int i = 0; i < 5; i++) {
            limiter.fail();
        }
        assertTrue(limiter.isLocked());
        assertEquals(30, limiter.secondsLeft());
        clock.advance(Duration.ofSeconds(29));
        assertTrue(limiter.isLocked());
        clock.advance(Duration.ofSeconds(1));
        assertFalse(limiter.isLocked());
    }

    @Test
    void successResetsTheCounter() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new FakeClock());
        for (int i = 0; i < 4; i++) {
            limiter.fail();
        }
        limiter.reset();
        limiter.fail();
        assertFalse(limiter.isLocked());
    }
}
