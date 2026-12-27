package com.clienthub.invoice;

import com.clienthub.common.Money;
import com.clienthub.timesheet.TimeEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
public class InvoiceLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Invoice invoice;

    /** Unique in the database, so the same time can't be billed twice. Null after the invoice was voided. */
    @ManyToOne(fetch = FetchType.LAZY)
    private TimeEntry timeEntry;

    private String description;

    private int minutes;

    private BigDecimal hourlyRate;

    private BigDecimal amount;

    protected InvoiceLine() {
    }

    InvoiceLine(Invoice invoice, TimeEntry timeEntry, String description, BigDecimal hourlyRate) {
        this.invoice = invoice;
        this.timeEntry = timeEntry;
        this.description = description;
        this.minutes = timeEntry.getMinutes();
        this.hourlyRate = hourlyRate;
        this.amount = Money.forMinutes(hourlyRate, minutes);
    }

    void releaseTime() {
        timeEntry = null;
    }

    public Long getId() {
        return id;
    }

    public TimeEntry getTimeEntry() {
        return timeEntry;
    }

    public String getDescription() {
        return description;
    }

    public int getMinutes() {
        return minutes;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
