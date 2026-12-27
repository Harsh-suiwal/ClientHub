package com.clienthub.sla;

import java.time.Instant;

/** How much of the promised working time is used at one moment. */
public record Deadline(Instant dueAt, long totalMinutes, long leftMinutes, boolean passed) {

    private static final int WARNING_PERCENT = 80;

    /** Pass the pause time as "at" when the ticket is paused, because its clock stands still. */
    public static Deadline measure(BusinessClock clock, Instant at, Instant dueAt, long totalMinutes) {
        return new Deadline(dueAt, totalMinutes, clock.between(at, dueAt).toMinutes(), at.isAfter(dueAt));
    }

    public int percentUsed() {
        if (passed || totalMinutes <= 0) {
            return 100;
        }
        return (int) Math.clamp(100 - leftMinutes * 100 / totalMinutes, 0, 100);
    }

    public boolean nearlyDue() {
        return !passed && percentUsed() >= WARNING_PERCENT;
    }
}
