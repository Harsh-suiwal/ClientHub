package com.clienthub.common;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** The company works in India: dates such as "today" and "this month" use this zone. */
public final class AppTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private AppTime() {
    }

    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock.withZone(ZONE));
    }
}
