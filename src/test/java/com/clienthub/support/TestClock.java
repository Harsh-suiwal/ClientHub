package com.clienthub.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock that stands still until a test moves it. It starts on Monday 2 March 2026 at 10:00 in India. */
public class TestClock extends Clock {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private volatile Instant now;

    public TestClock() {
        reset();
    }

    public void reset() {
        set("2026-03-02T10:00");
    }

    public void set(String indianTime) {
        now = LocalDateTime.parse(indianTime).atZone(INDIA).toInstant();
    }

    public void set(Instant instant) {
        now = instant;
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(now, zone);
    }
}
