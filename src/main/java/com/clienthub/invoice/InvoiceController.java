package com.clienthub.invoice;

import com.clienthub.client.ClientService;
import com.clienthub.common.AppTime;
import com.clienthub.common.RuleException;
import com.clienthub.user.CurrentUser;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/invoices")
@PreAuthorize("hasAnyRole('CLIENT', 'MANAGER')")
public class InvoiceController {

    private final InvoiceService invoices;
    private final InvoicePdf pdf;
    private final ClientService clients;
    private final Clock clock;

    public InvoiceController(InvoiceService invoices, InvoicePdf pdf, ClientService clients, Clock clock) {
        this.invoices = invoices;
        this.pdf = pdf;
        this.clients = clients;
        this.clock = clock;
    }

    @GetMapping
    public String list(@RequestParam(required = false) InvoiceStatus status,
                       @RequestParam(defaultValue = "1") int page, @AuthenticationPrincipal CurrentUser me,
                       Model model) {
        model.addAttribute("page", invoices.search(status, page, me));
        model.addAttribute("status", status);
        model.addAttribute("statuses", InvoiceStatus.values());
        if (me.isManager()) {
            model.addAttribute("unbilled", invoices.unbilled());
        }
        return "invoices/list";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('MANAGER')")
    public String create(@RequestParam(required = false) Long clientId,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model) {
        LocalDate today = AppTime.today(clock);
        InvoiceForm form = new InvoiceForm();
        form.setClientId(clientId);
        form.setPeriodStart(from == null ? today.withDayOfMonth(1) : from);
        form.setPeriodEnd(to == null ? today : to);
        return showForm(form, model);
    }

    @PostMapping
    @PreAuthorize("hasRole('MANAGER')")
    public String create(@Valid @ModelAttribute("form") InvoiceForm form, BindingResult errors, Model model,
                         RedirectAttributes redirect) {
        if (form.getPeriodStart() != null && form.getPeriodEnd() != null
                && form.getPeriodEnd().isBefore(form.getPeriodStart())) {
            errors.rejectValue("periodEnd", "order", "The last day must not be before the first day");
        }
        if (!errors.hasErrors()) {
            try {
                Long id = invoices.create(form);
                redirect.addFlashAttribute("flash", "Draft invoice created. Check it, then issue it.");
                return "redirect:/invoices/" + id;
            } catch (RuleException e) {
                errors.reject("rule", e.getMessage());
            } catch (DataIntegrityViolationException | ConcurrencyFailureException e) {
                throw new RuleException("Another manager has just billed some of this time. "
                        + "Look at the invoice list before you try again.");
            }
        }
        return showForm(form, model);
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me, Model model) {
        InvoiceView invoice = invoices.view(id, me);
        model.addAttribute("i", invoice);
        model.addAttribute("moves", me.isManager() ? invoice.status().next().stream().sorted().toList() : null);
        return "invoices/view";
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @AuthenticationPrincipal CurrentUser me) {
        InvoiceView invoice = invoices.view(id, me);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(invoice.invoiceNo() + ".pdf").build().toString())
                .body(pdf.render(invoice));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasRole('MANAGER')")
    public String move(@PathVariable Long id, @RequestParam InvoiceStatus to, RedirectAttributes redirect) {
        invoices.move(id, to);
        redirect.addFlashAttribute("flash", switch (to) {
            case ISSUED -> "Invoice issued. The client can see it now.";
            case PAID -> "Invoice marked as paid";
            case VOID -> "Invoice voided. Its time can be billed again.";
            case DRAFT -> "Status updated";
        });
        return "redirect:/invoices/" + id;
    }

    private String showForm(InvoiceForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("clients", clients.options());
        model.addAttribute("unbilled", invoices.unbilled());
        return "invoices/new";
    }
}
