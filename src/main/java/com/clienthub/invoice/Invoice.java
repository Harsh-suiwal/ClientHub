package com.clienthub.invoice;

import com.clienthub.client.Client;
import com.clienthub.common.Labels;
import com.clienthub.common.Money;
import com.clienthub.common.RuleException;
import com.clienthub.timesheet.TimeEntry;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The entity calculates its own totals, so they always match the lines. */
@Entity
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String invoiceNo;

    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;

    private LocalDate periodStart;

    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private InvoiceStatus status = InvoiceStatus.DRAFT;

    private BigDecimal subtotal = BigDecimal.ZERO;

    private BigDecimal taxRate;

    private BigDecimal taxAmount = BigDecimal.ZERO;

    private BigDecimal total = BigDecimal.ZERO;

    private Instant createdAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<InvoiceLine> lines = new ArrayList<>();

    @Version
    private long version;

    protected Invoice() {
    }

    public Invoice(Client client, LocalDate periodStart, LocalDate periodEnd, BigDecimal taxRate, Instant now) {
        this.client = client;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.taxRate = taxRate;
        this.createdAt = now;
        // The real number needs the database id, so a unique placeholder is used for the insert
        this.invoiceNo = "NEW-" + UUID.randomUUID();
    }

    /** INV-2026-00012 for id 12. The id is unique, so the number is too. */
    public void assignNumber() {
        invoiceNo = "INV-%d-%05d".formatted(periodEnd.getYear(), id);
    }

    /** Adds rounded lines first, then calculates the tax on their sum. */
    public void addLine(TimeEntry entry, String description, BigDecimal hourlyRate) {
        InvoiceLine line = new InvoiceLine(this, entry, description, hourlyRate);
        lines.add(line);
        subtotal = subtotal.add(line.getAmount());
        taxAmount = Money.tax(subtotal, taxRate);
        total = subtotal.add(taxAmount);
    }

    public void moveTo(InvoiceStatus target) {
        if (!status.next().contains(target)) {
            throw new RuleException("An invoice can't go from " + Labels.of(status) + " to " + Labels.of(target));
        }
        if (target == InvoiceStatus.VOID) {
            // The time can be billed again. The text and amounts of this invoice stay.
            lines.forEach(InvoiceLine::releaseTime);
        }
        status = target;
    }

    public Long getId() {
        return id;
    }

    public String getInvoiceNo() {
        return invoiceNo;
    }

    public Client getClient() {
        return client;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceLine> getLines() {
        return lines;
    }
}
