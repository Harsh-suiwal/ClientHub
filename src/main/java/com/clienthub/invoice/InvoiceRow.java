package com.clienthub.invoice;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InvoiceRow(Long id, String invoiceNo, String clientName, LocalDate periodStart, LocalDate periodEnd,
                         InvoiceStatus status, BigDecimal total, Instant createdAt) {
}
