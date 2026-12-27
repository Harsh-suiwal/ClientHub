package com.clienthub.invoice;

import com.clienthub.client.Client;
import com.clienthub.client.ClientRepository;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import com.clienthub.contract.Contract;
import com.clienthub.notification.OutboxService;
import com.clienthub.timesheet.TimeEntry;
import com.clienthub.timesheet.TimeEntryRepository;
import com.clienthub.user.CurrentUser;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InvoiceService {

    private final InvoiceRepository invoices;
    private final TimeEntryRepository timeEntries;
    private final ClientRepository clients;
    private final OutboxService outbox;
    private final Clock clock;

    public InvoiceService(InvoiceRepository invoices, TimeEntryRepository timeEntries, ClientRepository clients,
                          OutboxService outbox, Clock clock) {
        this.invoices = invoices;
        this.timeEntries = timeEntries;
        this.clients = clients;
        this.outbox = outbox;
        this.clock = clock;
    }

    /** Clients see only their own issued and paid invoices. A null status means all statuses. */
    @Transactional(readOnly = true)
    public Page<InvoiceRow> search(InvoiceStatus status, int page, CurrentUser me) {
        List<InvoiceStatus> statuses = Arrays.stream(InvoiceStatus.values())
                .filter(s -> status == null || s == status)
                .filter(s -> !me.isClient() || s.isVisibleToClient()).toList();
        return invoices.search(me.getClientId(), statuses, page);
    }

    @Transactional(readOnly = true)
    public List<TimeEntryRepository.Unbilled> unbilled() {
        return timeEntries.unbilled();
    }

    @Transactional(readOnly = true)
    public InvoiceView view(Long id, CurrentUser me) {
        Invoice i = invoices.requireWithLines(id);
        if (me.isClient() && !(i.getClient().getId().equals(me.getClientId()) && i.getStatus().isVisibleToClient())) {
            throw new NotFoundException("Invoice " + id + " is not visible to this client");
        }
        List<InvoiceView.Line> lines = i.getLines().stream().map(l -> new InvoiceView.Line(l.getDescription(),
                l.getMinutes(), l.getHourlyRate(), l.getAmount())).toList();
        return new InvoiceView(id, i.getInvoiceNo(), i.getClient().getName(), i.getClient().getCode(),
                i.getClient().getBillingEmail(), i.getPeriodStart(), i.getPeriodEnd(), i.getStatus(),
                i.getSubtotal(), i.getTaxRate(), i.getTaxAmount(), i.getTotal(), i.getCreatedAt(), lines,
                lines.stream().mapToLong(InvoiceView.Line::minutes).sum());
    }

    /**
     * One transaction: lock the unbilled time, calculate the lines, save everything.
     * If two managers do this together, the unique time_entry_id lets only one of them succeed.
     */
    public Long create(InvoiceForm form) {
        Client client = clients.require(form.getClientId());
        List<TimeEntry> entries =
                timeEntries.lockUnbilled(client.getId(), form.getPeriodStart(), form.getPeriodEnd());
        if (entries.isEmpty()) {
            throw new RuleException("There is no approved, billable and unbilled time for " + client.getName()
                    + " in this period");
        }
        Invoice invoice = new Invoice(client, form.getPeriodStart(), form.getPeriodEnd(), form.getTaxRate(),
                clock.instant());
        entries.forEach(entry -> invoice.addLine(entry, describe(entry), contractOf(entry).getHourlyRate()));
        invoices.save(invoice);
        invoice.assignNumber();
        return invoice.getId();
    }

    public void move(Long id, InvoiceStatus target) {
        Invoice invoice = invoices.requireWithLines(id);
        invoice.moveTo(target);
        if (target == InvoiceStatus.ISSUED) {
            outbox.add(invoice.getClient().getBillingEmail(), "Invoice " + invoice.getInvoiceNo(),
                    "A new invoice is ready in ClientHub.");
        }
    }

    private static Contract contractOf(TimeEntry entry) {
        return entry.getTicket() != null ? entry.getTicket().getContract() : entry.getProject().getContract();
    }

    /** The engineer's note is not included, because the client reads this text. */
    private static String describe(TimeEntry entry) {
        String target = entry.getTicket() != null
                ? "Ticket #" + entry.getTicket().getId() + " " + entry.getTicket().getTitle()
                : "Project " + entry.getProject().getName();
        return entry.getWorkDate() + " | " + target + " | " + entry.getUser().getFullName();
    }
}
