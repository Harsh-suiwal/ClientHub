package com.clienthub.sla;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Working hours and holidays that contracts share. */
@Entity
public class BusinessCalendar {

    private static final Comparator<CalendarHours> BY_TIME =
            Comparator.comparing(CalendarHours::dayOfWeek).thenComparing(CalendarHours::opensMinute);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String timeZone;

    @ElementCollection
    @CollectionTable(name = "calendar_hours", joinColumns = @JoinColumn(name = "calendar_id"))
    private Set<CalendarHours> hours = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "calendar_holiday", joinColumns = @JoinColumn(name = "calendar_id"))
    @Column(name = "holiday_date")
    private Set<LocalDate> holidays = new HashSet<>();

    protected BusinessCalendar() {
    }

    public BusinessCalendar(String name, String timeZone, Collection<CalendarHours> hours,
                            Collection<LocalDate> holidays) {
        change(name, timeZone, hours, holidays);
    }

    public final void change(String name, String timeZone, Collection<CalendarHours> newHours,
                             Collection<LocalDate> newHolidays) {
        if (newHours.isEmpty()) {
            throw new IllegalArgumentException("A calendar needs at least one opening window");
        }
        this.name = name;
        this.timeZone = timeZone;
        hours.clear();
        hours.addAll(newHours);
        holidays.clear();
        holidays.addAll(newHolidays);
    }

    public BusinessClock clock() {
        Map<DayOfWeek, List<BusinessClock.Window>> windows = getHours().stream().collect(Collectors.groupingBy(
                CalendarHours::dayOfWeek,
                Collectors.mapping(h -> new BusinessClock.Window(h.opensMinute(), h.closesMinute()),
                        Collectors.toList())));
        return new BusinessClock(ZoneId.of(timeZone), windows, holidays);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTimeZone() {
        return timeZone;
    }

    /** Sorted by day and opening time. */
    public List<CalendarHours> getHours() {
        List<CalendarHours> sorted = new ArrayList<>(hours);
        sorted.sort(BY_TIME);
        return sorted;
    }

    public List<LocalDate> getHolidays() {
        return List.copyOf(new TreeSet<>(holidays));
    }
}
