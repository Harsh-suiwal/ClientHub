package com.clienthub.timesheet;

import java.time.LocalDate;
import java.util.List;

/** One week of one engineer, Monday to Sunday. */
public record WeekView(LocalDate monday, List<Day> days, List<TimeRow> entries, long totalMinutes,
                       long billableMinutes, long openEntries) {

    public record Day(LocalDate date, long minutes, boolean today) {
    }

    public LocalDate getPrevious() {
        return monday.minusWeeks(1);
    }

    public LocalDate getNext() {
        return monday.plusWeeks(1);
    }

    public LocalDate getSunday() {
        return monday.plusDays(6);
    }
}
