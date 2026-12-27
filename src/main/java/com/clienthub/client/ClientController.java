package com.clienthub.client;

import com.clienthub.common.RuleException;
import com.clienthub.user.SessionService;
import jakarta.validation.Valid;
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
@RequestMapping("/admin/clients")
@PreAuthorize("hasRole('ADMIN')")
public class ClientController {

    private final ClientService clients;
    private final SessionService sessions;

    public ClientController(ClientService clients, SessionService sessions) {
        this.clients = clients;
        this.sessions = sessions;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", clients.list(page));
        return "admin/clients";
    }

    @GetMapping("/new")
    public String create(Model model) {
        model.addAttribute("form", new ClientForm());
        return "admin/client-form";
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("form", clients.form(id));
        return "admin/client-form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") ClientForm form, BindingResult errors,
                       RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                clients.save(form);
                if (!form.isActive()) {
                    sessions.logOut(user -> user.isClient() && user.getClientId().equals(form.getId()));
                }
                redirect.addFlashAttribute("flash", "Saved " + form.getName());
                return "redirect:/admin/clients";
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return "admin/client-form";
    }
}
