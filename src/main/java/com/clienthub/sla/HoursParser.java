package com.clienthub.sla;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the text fields of the calendar form. Every problem is an IllegalArgumentException with a clear message. */
final class HoursParser {

    private static final Pattern WINDOW = Pattern.compile("(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})");

    private HoursParser() {
    }

    static List<CalendarHours> hours(DayOfWeek day, String text) {
        List<CalendarHours> result = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        for (String part : text.split(",")) {
            Matcher matcher = WINDOW.matcher(part.trim());
            if (!matcher.matches()) {
                throw new IllegalArgumentException("Write hours like 09:00-13:00, 14:00-18:00");
            }
            int opens = minute(matcher.group(1), matcher.group(2));
            int closes = minute(matcher.group(3), matcher.group(4));
            if (opens >= closes) {
                throw new IllegalArgumentException("Closing time must be after opening time");
            }
            for (CalendarHours other : result) {
                if (opens < other.closesMinute() && other.opensMinute() < closes) {
                    throw new IllegalArgumentException("These hours overlap");
                }
            }
            result.add(new CalendarHours(day, opens, closes));
        }
        return result;
    }

    static List<LocalDate> holidays(String text) {
        List<LocalDate> result = new ArrayList<>();
        for (String line : (text == null ? "" : text).split("[\\s,]+")) {
            if (line.isBlank()) {
                continue;
            }
            try {
                result.add(LocalDate.parse(line));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("\"" + line + "\" is not a date like 2026-01-26");
            }
        }
        return result;
    }

    private static int minute(String hours, String minutes) {
        int minute = Integer.parseInt(hours) * 60 + Integer.parseInt(minutes);
        if (Integer.parseInt(minutes) > 59 || minute > 1440) {
            throw new IllegalArgumentException("Times go from 00:00 to 24:00");
        }
        return minute;
    }
}
