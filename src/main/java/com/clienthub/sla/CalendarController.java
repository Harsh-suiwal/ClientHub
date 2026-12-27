package com.clienthub.sla;

import com.clienthub.common.RuleException;
import jakarta.validation.Valid;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/calendars")
@PreAuthorize("hasRole('ADMIN')")
public class CalendarController {

    private final CalendarService calendars;

    public CalendarController(CalendarService calendars) {
        this.calendars = calendars;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", calendars.list(page));
        return "admin/calendars";
    }

    @GetMapping("/new")
    public String create(Model model) {
        return showForm(new CalendarForm(), model);
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        return showForm(calendars.form(id), model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") CalendarForm form, BindingResult errors, Model model,
                       RedirectAttributes redirect) {
        if (form.getTimeZone() != null && !ZoneId.getAvailableZoneIds().contains(form.getTimeZone())) {
            errors.rejectValue("timeZone", "zone", "Use a zone name such as Asia/Kolkata");
        }
        List<CalendarHours> hours = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            try {
                hours.addAll(HoursParser.hours(day, form.getHours().get(day)));
            } catch (IllegalArgumentException e) {
                errors.rejectValue("hours[" + day + "]", "hours", e.getMessage());
            }
        }
        List<LocalDate> holidays = List.of();
        try {
            holidays = HoursParser.holidays(form.getHolidays());
        } catch (IllegalArgumentException e) {
            errors.rejectValue("holidays", "date", e.getMessage());
        }
        if (!errors.hasErrors() && hours.isEmpty()) {
            errors.reject("empty", "Open the calendar on at least one day");
        }
        if (!errors.hasErrors()) {
            try {
                calendars.save(form, hours, holidays);
                redirect.addFlashAttribute("flash", "Saved " + form.getName());
                return "redirect:/admin/calendars";
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return showForm(form, model);
    }

    private static String showForm(CalendarForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("days", DayOfWeek.values());
        return "admin/calendar-form";
    }
}
