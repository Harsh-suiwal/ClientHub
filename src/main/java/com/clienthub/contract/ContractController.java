package com.clienthub.contract;

import com.clienthub.client.ClientService;
import com.clienthub.common.RuleException;
import com.clienthub.sla.CalendarService;
import com.clienthub.ticket.Priority;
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
@RequestMapping("/admin/contracts")
@PreAuthorize("hasRole('ADMIN')")
public class ContractController {

    private final ContractService contracts;
    private final ClientService clients;
    private final CalendarService calendars;

    public ContractController(ContractService contracts, ClientService clients, CalendarService calendars) {
        this.contracts = contracts;
        this.clients = clients;
        this.calendars = calendars;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", contracts.list(page));
        return "admin/contracts";
    }

    @GetMapping("/new")
    public String create(Model model) {
        return showForm(new ContractForm(), model);
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        return showForm(contracts.form(id), model);
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") ContractForm form, BindingResult errors, Model model,
                       RedirectAttributes redirect) {
        if (form.getStartsOn() != null && form.getEndsOn() != null && form.getEndsOn().isBefore(form.getStartsOn())) {
            errors.rejectValue("endsOn", "order", "The end date must not be before the start date");
        }
        form.getPolicies().forEach((priority, policy) -> checkPolicy(priority, policy, errors));
        if (!errors.hasErrors()) {
            try {
                contracts.save(form);
                redirect.addFlashAttribute("flash", "Saved " + form.getName());
                return "redirect:/admin/contracts";
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            }
        }
        return showForm(form, model);
    }

    private static void checkPolicy(Priority priority, ContractForm.PolicyForm policy, BindingResult errors) {
        Integer response = policy.getResponseMinutes();
        Integer resolution = policy.getResolutionMinutes();
        String path = "policies[" + priority + "].resolutionMinutes";
        if ((response == null) != (resolution == null)) {
            errors.rejectValue(path, "both", "Fill both times, or leave both empty");
        } else if (response != null && resolution < response) {
            errors.rejectValue(path, "order", "Resolution can't be shorter than response");
        }
    }

    private String showForm(ContractForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("clients", clients.options());
        model.addAttribute("calendars", calendars.options());
        model.addAttribute("priorities", Priority.values());
        return "admin/contract-form";
    }
}
