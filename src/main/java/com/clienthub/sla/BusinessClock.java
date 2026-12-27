package com.clienthub.sla;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Measures time in working hours. Plain Java: no Spring and no database.
 *
 * <p>Example: with hours of 9:00 to 18:00 on weekdays, 4 hours from Friday 17:00 ends on Monday at 12:00.
 */
public final class BusinessClock {

    private static final int MINUTES_PER_DAY = 1440;
    /** A calendar that never opens would loop forever, so the search stops after ten years. */
    private static final int MAX_DAYS = 3660;

    /** One opening window in minutes from midnight. */
    public record Window(int opens, int closes) {
    }

    private final ZoneId zone;
    private final Map<DayOfWeek, List<Window>> hours;
    private final Set<LocalDate> holidays;

    /** The windows of each day must be sorted and must not overlap. */
    public BusinessClock(ZoneId zone, Map<DayOfWeek, List<Window>> hours, Set<LocalDate> holidays) {
        this.zone = zone;
        this.hours = Map.copyOf(hours);
        this.holidays = Set.copyOf(holidays);
    }

    /** Returns the moment when this much working time has passed since start. */
    public Instant add(Instant start, Duration work) {
        if (work.isNegative()) {
            throw new IllegalArgumentException("Working time can't be negative");
        }
        if (work.isZero()) {
            return start;
        }
        Duration left = work;
        LocalDate day = start.atZone(zone).toLocalDate();
        for (int i = 0; i < MAX_DAYS; i++, day = day.plusDays(1)) {
            for (Window window : windowsOn(day)) {
                Instant from = later(start, at(day, window.opens()));
                Instant to = at(day, window.closes());
                if (!from.isBefore(to)) {
                    continue; // this window closed before we started
                }
                Duration available = Duration.between(from, to);
                if (left.compareTo(available) <= 0) {
                    return from.plus(left);
                }
                left = left.minus(available);
            }
        }
        throw new IllegalStateException("This calendar does not have enough working hours");
    }

    /** Returns the working time between two moments. Zero when end is not after start. */
    public Duration between(Instant start, Instant end) {
        Duration total = Duration.ZERO;
        if (!end.isAfter(start)) {
            return total;
        }
        LocalDate lastDay = end.atZone(zone).toLocalDate();
        for (LocalDate day = start.atZone(zone).toLocalDate(); !day.isAfter(lastDay); day = day.plusDays(1)) {
            for (Window window : windowsOn(day)) {
                Instant from = later(start, at(day, window.opens()));
                Instant to = at(day, window.closes());
                if (end.isBefore(to)) {
                    to = end;
                }
                if (from.isBefore(to)) {
                    total = total.plus(Duration.between(from, to));
                }
            }
        }
        return total;
    }

    private List<Window> windowsOn(LocalDate day) {
        return holidays.contains(day) ? List.of() : hours.getOrDefault(day.getDayOfWeek(), List.of());
    }

    private Instant at(LocalDate day, int minute) {
        if (minute == MINUTES_PER_DAY) {
            return day.plusDays(1).atStartOfDay(zone).toInstant();
        }
        return day.atTime(minute / 60, minute % 60).atZone(zone).toInstant();
    }

    private static Instant later(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }
}
