package com.clienthub.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.clienthub.client.Client;
import com.clienthub.common.RuleException;
import com.clienthub.timesheet.TimeEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InvoiceTest {

    private final Invoice invoice = new Invoice(new Client("C1", "Client", "c@x.test"), LocalDate.of(2026, 3, 1),
            LocalDate.of(2026, 3, 31), new BigDecimal("18"), Instant.parse("2026-04-01T04:30:00Z"));

    @Test
    void addsTheRoundedLinesAndThenTheTax() {
        for (int i = 0; i < 3; i++) {
            invoice.addLine(time(20), "Work", new BigDecimal("1000.00"));
        }
        assertThat(invoice.getLines()).extracting(InvoiceLine::getAmount)
                .containsOnly(new BigDecimal("333.33"));
        assertThat(invoice.getSubtotal()).isEqualTo("999.99");
        assertThat(invoice.getTaxAmount()).isEqualTo("180.00");
        assertThat(invoice.getTotal()).isEqualTo("1179.99");
    }

    @Test
    void voidingFreesTheTimeAndKeepsTheAmounts() {
        invoice.addLine(time(60), "Work", new BigDecimal("1000.00"));
        invoice.moveTo(InvoiceStatus.ISSUED);
        invoice.moveTo(InvoiceStatus.VOID);
        InvoiceLine line = invoice.getLines().getFirst();
        assertThat(line.getTimeEntry()).isNull();
        assertThat(line.getAmount()).isEqualTo("1000.00");
        assertThat(invoice.getTotal()).isEqualTo("1180.00");
    }

    @Test
    void refusesWrongStatusChanges() {
        assertRefused(InvoiceStatus.PAID);
        invoice.moveTo(InvoiceStatus.ISSUED);
        assertRefused(InvoiceStatus.DRAFT);
        invoice.moveTo(InvoiceStatus.PAID);
        assertRefused(InvoiceStatus.VOID);
        assertRefused(InvoiceStatus.ISSUED);
    }

    private void assertRefused(InvoiceStatus target) {
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> invoice.moveTo(target));
    }

    private static TimeEntry time(int minutes) {
        TimeEntry entry = mock(TimeEntry.class);
        when(entry.getMinutes()).thenReturn(minutes);
        return entry;
    }
}
