package com.clienthub.user;

import com.clienthub.assignment.SkillService;
import com.clienthub.client.ClientService;
import com.clienthub.common.Option;
import com.clienthub.common.RuleException;
import jakarta.validation.Valid;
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
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private static final int MIN_PASSWORD = 8;

    private final UserService users;
    private final ClientService clients;
    private final SkillService skills;
    private final SessionService sessions;

    public UserController(UserService users, ClientService clients, SkillService skills,
                          SessionService sessions) {
        this.users = users;
        this.clients = clients;
        this.skills = skills;
        this.sessions = sessions;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "1") int page,
                       Model model) {
        model.addAttribute("page", users.search(q.trim(), page));
        model.addAttribute("q", q);
        return "admin/users";
    }

    @GetMapping("/new")
    public String create(Model model) {
        return showForm(new UserForm(), model);
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        return showForm(users.form(id), model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") UserForm form, BindingResult errors, Model model,
                       @AuthenticationPrincipal CurrentUser me, RedirectAttributes redirect) {
        String password = form.getPassword() == null ? "" : form.getPassword();
        if (form.getId() == null && password.isBlank()) {
            errors.rejectValue("password", "required", "Enter a first password");
        } else if (!password.isBlank() && password.length() < MIN_PASSWORD) {
            errors.rejectValue("password", "short", "Use at least " + MIN_PASSWORD + " characters");
        }
        if (form.getRole() == Role.CLIENT && form.getClientId() == null) {
            errors.rejectValue("clientId", "required", "Choose the client company of this user");
        }
        if (!errors.hasErrors()) {
            try {
                users.save(form, me);
                // The person logs in again with the new role. Administrators keep their own session.
                sessions.logOut(user -> user.getId().equals(form.getId()) && !user.equals(me));
                redirect.addFlashAttribute("flash", "Saved " + form.getFullName());
                return "redirect:/admin/users";
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return showForm(form, model);
    }

    private String showForm(UserForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("roles", Option.of(Role.values()));
        model.addAttribute("clients", clients.options());
        model.addAttribute("skills", skills.options());
        return "admin/user-form";
    }
}
