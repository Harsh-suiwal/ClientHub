package com.clienthub.timesheet;

import com.clienthub.common.AppTime;
import com.clienthub.common.RuleException;
import com.clienthub.user.CurrentUser;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
@RequestMapping("/timesheets")
@PreAuthorize("hasRole('ENGINEER')")
public class TimesheetController {

    private final TimesheetService timesheets;
    private final Clock clock;

    public TimesheetController(TimesheetService timesheets, Clock clock) {
        this.timesheets = timesheets;
        this.clock = clock;
    }

    @GetMapping
    public String week(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                       @RequestParam(defaultValue = "") String target, @AuthenticationPrincipal CurrentUser me,
                       Model model) {
        TimeForm form = new TimeForm();
        form.setWorkDate(AppTime.today(clock));
        form.setTarget(target);
        return showWeek(form, week, me, model);
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me, Model model) {
        TimeForm form = timesheets.form(id, me);
        return showWeek(form, form.getWorkDate(), me, model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") TimeForm form, BindingResult errors,
                       @AuthenticationPrincipal CurrentUser me, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                timesheets.save(form, me);
                redirect.addFlashAttribute("flash", "Time saved as a draft");
                return "redirect:/timesheets?week=" + form.getWorkDate();
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return showWeek(form, form.getWorkDate(), me, model);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                         @AuthenticationPrincipal CurrentUser me, RedirectAttributes redirect) {
        timesheets.delete(id, me);
        redirect.addFlashAttribute("flash", "Time entry deleted");
        return "redirect:/timesheets?week=" + week;
    }

    @PostMapping("/submit")
    public String submit(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                         @AuthenticationPrincipal CurrentUser me, RedirectAttributes redirect) {
        int count = timesheets.submitWeek(week, me);
        redirect.addFlashAttribute("flash", count == 0 ? "There was nothing to submit"
                : count + (count == 1 ? " entry" : " entries") + " sent for approval");
        return "redirect:/timesheets?week=" + week;
    }

    private String showWeek(TimeForm form, LocalDate week, CurrentUser me, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("week", timesheets.week(week, me));
        model.addAttribute("targets", timesheets.targets(me));
        return "timesheets/week";
    }
}
