package kg.ecla.debttracker.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Lockout rule: after 5 wrong passwords in a row, block login for 30 seconds.
 * Kept in memory for the life of the app, so restarting the app resets it
 * (a known limitation, listed in the README).
 */
public class LoginAttemptLimiter {
    public static final int MAX_ATTEMPTS = 5;
    public static final Duration LOCK_TIME = Duration.ofSeconds(30);

    private final Clock clock;
    private int failedInARow = 0;
    private Instant lockedUntil = Instant.MIN;

    public LoginAttemptLimiter() {
        this(Clock.systemUTC());
    }

    /** Tests pass a fake clock so they do not have to wait 30 seconds. */
    public LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean isLocked() {
        return clock.instant().isBefore(lockedUntil);
    }

    /** Seconds until login is allowed again, rounded up (0 when not locked). */
    public synchronized long secondsLeft() {
        if (!isLocked()) {
            return 0;
        }
        long millis = Duration.between(clock.instant(), lockedUntil).toMillis();
        return (millis + 999) / 1000;
    }

    /** A wrong password. The 5th one in a row starts the lock. */
    public synchronized void fail() {
        failedInARow++;
        if (failedInARow >= MAX_ATTEMPTS) {
            lockedUntil = clock.instant().plus(LOCK_TIME);
            failedInARow = 0;
        }
    }

    /** A successful login resets the counter. */
    public synchronized void reset() {
        failedInARow = 0;
        lockedUntil = Instant.MIN;
    }
}
