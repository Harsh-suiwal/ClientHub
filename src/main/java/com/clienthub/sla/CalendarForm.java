package com.clienthub.sla;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.util.EnumMap;
import java.util.Map;

public class CalendarForm {

    private Long id;

    @NotBlank(message = "Enter a name")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Enter a time zone")
    private String timeZone = "Asia/Kolkata";

    /** One text per day, such as "09:00-13:00, 14:00-18:00". Empty means closed. */
    private Map<DayOfWeek, String> hours = new EnumMap<>(DayOfWeek.class);

    /** One date per line, such as 2026-01-26. */
    private String holidays = "";

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public Map<DayOfWeek, String> getHours() {
        return hours;
    }

    public void setHours(Map<DayOfWeek, String> hours) {
        this.hours = hours;
    }

    public String getHolidays() {
        return holidays;
    }

    public void setHolidays(String holidays) {
        this.holidays = holidays;
    }
}
