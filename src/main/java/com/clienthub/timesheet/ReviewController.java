package com.clienthub.timesheet;

import com.clienthub.user.CurrentUser;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/timesheets/review")
@PreAuthorize("hasRole('MANAGER')")
public class ReviewController {

    private static final int MAX_REASON = 300;

    private final TimesheetService timesheets;

    public ReviewController(TimesheetService timesheets) {
        this.timesheets = timesheets;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", timesheets.submitted(page));
        return "timesheets/review";
    }

    @PostMapping("/approve")
    public String approve(@RequestParam(defaultValue = "") List<Long> ids, @AuthenticationPrincipal CurrentUser me,
                          RedirectAttributes redirect) {
        if (ids.isEmpty()) {
            redirect.addFlashAttribute("flashError", "Select at least one entry");
        } else {
            timesheets.approve(ids, me);
            redirect.addFlashAttribute("flash", ids.size() + (ids.size() == 1 ? " entry" : " entries") + " approved");
        }
        return "redirect:/timesheets/review";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam String reason, @AuthenticationPrincipal CurrentUser me,
                         RedirectAttributes redirect) {
        String trimmed = reason.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_REASON) {
            redirect.addFlashAttribute("flashError", "Enter a reason of 1 to " + MAX_REASON + " characters");
        } else {
            timesheets.reject(id, trimmed, me);
            redirect.addFlashAttribute("flash", "Entry sent back to the engineer");
        }
        return "redirect:/timesheets/review";
    }
}
