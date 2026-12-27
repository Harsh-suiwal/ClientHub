package com.clienthub.invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Used by the page and by the PDF, so both always show the same numbers. */
public record InvoiceView(Long id, String invoiceNo, String clientName, String clientCode, String billingEmail,
                          LocalDate periodStart, LocalDate periodEnd, InvoiceStatus status, BigDecimal subtotal,
                          BigDecimal taxRate, BigDecimal taxAmount, BigDecimal total, Instant createdAt,
                          List<Line> lines, long totalMinutes) {

    public record Line(String description, int minutes, BigDecimal hourlyRate, BigDecimal amount) {
    }
}
