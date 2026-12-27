package com.clienthub.sla;

import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CalendarService {

    public record DayView(DayOfWeek day, List<CalendarHours> windows) {
    }

    public record CalendarView(Long id, String name, String timeZone, List<DayView> days, List<LocalDate> holidays) {
    }

    private final CalendarRepository calendars;

    public CalendarService(CalendarRepository calendars) {
        this.calendars = calendars;
    }

    @Transactional(readOnly = true)
    public Page<CalendarView> list(int number) {
        Page<BusinessCalendar> page = calendars.list(number);
        return new Page<>(page.items().stream().map(CalendarService::view).toList(), page.number(), page.total());
    }

    @Transactional(readOnly = true)
    public List<Option> options() {
        return calendars.findAll().stream().map(c -> Option.of(c.getId(), c.getName())).toList();
    }

    @Transactional(readOnly = true)
    public CalendarForm form(Long id) {
        BusinessCalendar calendar = calendars.require(id);
        CalendarForm form = new CalendarForm();
        form.setId(calendar.getId());
        form.setName(calendar.getName());
        form.setTimeZone(calendar.getTimeZone());
        for (CalendarHours h : calendar.getHours()) {
            form.getHours().merge(h.dayOfWeek(), h.opens() + "-" + h.closes(), (a, b) -> a + ", " + b);
        }
        form.setHolidays(calendar.getHolidays().stream().map(LocalDate::toString).collect(Collectors.joining("\n")));
        return form;
    }

    public void save(CalendarForm form, List<CalendarHours> hours, List<LocalDate> holidays) {
        String name = form.getName().trim();
        calendars.findByName(name).filter(other -> !other.getId().equals(form.getId())).ifPresent(other -> {
            throw new RuleException("Another calendar already has this name");
        });
        if (form.getId() == null) {
            calendars.save(new BusinessCalendar(name, form.getTimeZone(), hours, holidays));
        } else {
            calendars.require(form.getId()).change(name, form.getTimeZone(), hours, holidays);
        }
    }

    private static CalendarView view(BusinessCalendar calendar) {
        List<CalendarHours> hours = calendar.getHours();
        List<DayView> days = List.of(DayOfWeek.values()).stream()
                .map(day -> new DayView(day, hours.stream().filter(h -> h.dayOfWeek() == day).toList())).toList();
        return new CalendarView(calendar.getId(), calendar.getName(), calendar.getTimeZone(), days,
                calendar.getHolidays());
    }
}
