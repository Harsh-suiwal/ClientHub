package com.clienthub.project;

import com.clienthub.common.Option;
import com.clienthub.common.RuleException;
import com.clienthub.contract.ContractService;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.Role;
import com.clienthub.user.UserService;
import jakarta.validation.Valid;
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
@RequestMapping("/projects")
@PreAuthorize("hasRole('MANAGER')")
public class ProjectController {

    private static final int MAX_NAME = 120;

    private final ProjectService projects;
    private final ContractService contracts;
    private final UserService users;

    public ProjectController(ProjectService projects, ContractService contracts, UserService users) {
        this.projects = projects;
        this.contracts = contracts;
        this.users = users;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ENGINEER', 'MANAGER')")
    public String list(@RequestParam(required = false) ProjectStatus status,
                       @RequestParam(defaultValue = "1") int page, @AuthenticationPrincipal CurrentUser me,
                       Model model) {
        model.addAttribute("page", projects.search(status, page, me));
        model.addAttribute("status", status);
        model.addAttribute("statuses", ProjectStatus.values());
        return "projects/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ENGINEER', 'MANAGER')")
    public String view(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("p", projects.view(id, me));
        if (me.isManager()) {
            model.addAttribute("engineers", users.options(Role.ENGINEER));
        }
        return "projects/view";
    }

    @GetMapping("/new")
    public String create(@AuthenticationPrincipal CurrentUser me, Model model) {
        ProjectForm form = new ProjectForm();
        form.setManagerId(me.getId());
        return showForm(form, model);
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        return showForm(projects.form(id), model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") ProjectForm form, BindingResult errors, Model model,
                       RedirectAttributes redirect) {
        if (form.getStartsOn() != null && form.getEndsOn() != null && form.getEndsOn().isBefore(form.getStartsOn())) {
            errors.rejectValue("endsOn", "order", "The end date must not be before the start date");
        }
        if (!errors.hasErrors()) {
            try {
                Long id = projects.save(form);
                redirect.addFlashAttribute("flash", "Saved " + form.getName());
                return "redirect:/projects/" + id;
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return showForm(form, model);
    }

    @PostMapping("/{id}/members")
    public String addMember(@PathVariable Long id, @RequestParam Long userId, RedirectAttributes redirect) {
        projects.addMember(id, userId);
        redirect.addFlashAttribute("flash", "Member added");
        return "redirect:/projects/" + id;
    }

    @PostMapping("/{id}/members/{userId}/remove")
    public String removeMember(@PathVariable Long id, @PathVariable Long userId, RedirectAttributes redirect) {
        projects.removeMember(id, userId);
        redirect.addFlashAttribute("flash", "Member removed. Time that was already logged stays.");
        return "redirect:/projects/" + id;
    }

    @PostMapping("/{id}/milestones")
    public String addMilestone(@PathVariable Long id, @RequestParam String name,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueOn,
                               RedirectAttributes redirect) {
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME) {
            redirect.addFlashAttribute("flashError", "Enter a milestone name of 1 to " + MAX_NAME + " characters");
        } else {
            projects.addMilestone(id, trimmed, dueOn);
            redirect.addFlashAttribute("flash", "Milestone added");
        }
        return "redirect:/projects/" + id;
    }

    @PostMapping("/{id}/milestones/{milestoneId}/toggle")
    public String toggleMilestone(@PathVariable Long id, @PathVariable Long milestoneId) {
        projects.toggleMilestone(id, milestoneId);
        return "redirect:/projects/" + id;
    }

    private String showForm(ProjectForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("contracts", contracts.options());
        model.addAttribute("managers", users.options(Role.MANAGER));
        model.addAttribute("statuses", Option.of(ProjectStatus.values()));
        return "projects/form";
    }
}
