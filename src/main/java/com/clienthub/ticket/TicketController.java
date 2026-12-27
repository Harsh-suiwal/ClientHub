package com.clienthub.ticket;

import com.clienthub.assignment.AssignmentService;
import com.clienthub.client.ClientService;
import com.clienthub.common.Option;
import com.clienthub.common.RuleException;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.Role;
import com.clienthub.user.UserService;
import jakarta.validation.Valid;
import java.time.Clock;
import java.util.Optional;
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
@RequestMapping("/tickets")
@PreAuthorize("hasAnyRole('CLIENT', 'ENGINEER', 'MANAGER')")
public class TicketController {

    private final TicketService tickets;
    private final CategoryService categories;
    private final AssignmentService assignment;
    private final ClientService clients;
    private final UserService users;
    private final Clock clock;

    public TicketController(TicketService tickets, CategoryService categories, AssignmentService assignment,
                            ClientService clients, UserService users, Clock clock) {
        this.tickets = tickets;
        this.categories = categories;
        this.assignment = assignment;
        this.clients = clients;
        this.users = users;
        this.clock = clock;
    }

    @GetMapping
    public String list(@ModelAttribute("filter") TicketFilter filter, BindingResult ignoredBadFilters,
                       @RequestParam(defaultValue = "list") String view, @RequestParam(defaultValue = "1") int page,
                       @AuthenticationPrincipal CurrentUser me, Model model) {
        boolean board = view.equals("board");
        model.addAttribute("query", me.isClient() ? withoutClient(filter) : filter.getQuery());
        if (board) {
            model.addAttribute("board", tickets.board(filter, me));
        } else {
            model.addAttribute("page", tickets.search(filter, page, me));
        }
        model.addAttribute("view", board ? "board" : "list");
        model.addAttribute("counts", tickets.counts(me));
        model.addAttribute("now", clock.instant());
        model.addAttribute("statuses", Option.of(TicketStatus.values()));
        model.addAttribute("priorities", Option.of(Priority.values()));
        if (!me.isClient()) {
            model.addAttribute("clients", clients.options());
            model.addAttribute("engineers", users.options(Role.ENGINEER));
        }
        return "tickets/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('CLIENT')")
    public String create(@AuthenticationPrincipal CurrentUser me, Model model) {
        return showForm(new TicketForm(), me, model);
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public String create(@Valid @ModelAttribute("form") TicketForm form, BindingResult errors,
                         @AuthenticationPrincipal CurrentUser me, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                Long id = tickets.create(form, me);
                redirect.addFlashAttribute("flash", "Ticket #" + id + " is open. We will reply before the deadline.");
                return "redirect:/tickets/" + id;
            } catch (RuleException e) {
                errors.rejectValue("priority", "rule", e.getMessage());
            }
        }
        return showForm(form, me, model);
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me, Model model) {
        model.addAttribute("comment", new CommentForm());
        return showTicket(id, me, model);
    }

    @PostMapping("/{id}/comments")
    public String comment(@PathVariable Long id, @Valid @ModelAttribute("comment") CommentForm form,
                          BindingResult errors, @AuthenticationPrincipal CurrentUser me, Model model,
                          RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showTicket(id, me, model);
        }
        tickets.comment(id, form, me);
        redirect.addFlashAttribute("flash", form.isInternal() ? "Internal note added" : "Reply sent");
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/claim")
    @PreAuthorize("hasRole('ENGINEER')")
    public String claim(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me, RedirectAttributes redirect) {
        tickets.claim(id, me);
        redirect.addFlashAttribute("flash", "This ticket is yours");
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('MANAGER')")
    public String assign(@PathVariable Long id, @RequestParam Long engineerId,
                         @AuthenticationPrincipal CurrentUser me, RedirectAttributes redirect) {
        tickets.assign(id, engineerId, me);
        redirect.addFlashAttribute("flash", "Ticket assigned");
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/auto-assign")
    @PreAuthorize("hasRole('MANAGER')")
    public String autoAssign(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me,
                             RedirectAttributes redirect) {
        Optional<String> engineer = tickets.autoAssign(id, me);
        if (engineer.isPresent()) {
            redirect.addFlashAttribute("flash", "Assigned to " + engineer.get());
        } else {
            redirect.addFlashAttribute("flashError",
                    "No engineer with the right skill has free capacity. The ticket stays open.");
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/status")
    public String move(@PathVariable Long id, @RequestParam TicketStatus to, @AuthenticationPrincipal CurrentUser me,
                       RedirectAttributes redirect) {
        tickets.move(id, to, me);
        redirect.addFlashAttribute("flash", "Status updated");
        return "redirect:/tickets/" + id;
    }

    private String showForm(TicketForm form, CurrentUser me, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("categories", categories.options());
        model.addAttribute("priorities", Priority.values());
        model.addAttribute("promises", tickets.promises(me));
        return "tickets/new";
    }

    private String showTicket(Long id, CurrentUser me, Model model) {
        TicketView ticket = tickets.view(id, me);
        model.addAttribute("t", ticket);
        if (ticket.actions().assign()) {
            model.addAttribute("engineers", assignment.engineers());
        }
        return "tickets/view";
    }

    private static String withoutClient(TicketFilter filter) {
        filter.setClientId(null);
        return filter.getQuery();
    }
}
