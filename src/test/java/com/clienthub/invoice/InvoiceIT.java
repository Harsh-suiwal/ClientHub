package com.clienthub.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.clienthub.common.NotFoundException;
import com.clienthub.common.RuleException;
import com.clienthub.support.DatabaseTest;
import com.clienthub.support.Fixtures.Company;
import com.clienthub.user.CurrentUser;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;

class InvoiceIT extends DatabaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @Autowired
    private InvoiceService invoices;

    @Test
    void twoInvoicesAtTheSameTimeNeverShareATimeEntry() throws Exception {
        for (int round = 0; round < 5; round++) {
            Company company = fixtures.company();
            fixtures.approvedTime(company, TODAY, 20, 30, 40);

            List<Throwable> errors = together(2, i -> invoices.create(form(company)));

            assertThat(errors).hasSize(1).allMatch(e -> e instanceof RuleException
                    || e instanceof DataIntegrityViolationException || e instanceof ConcurrencyFailureException);
            assertThat(jdbc.queryForObject("""
                    select count(*) from invoice_line l join invoice i on i.id = l.invoice_id
                    where i.client_id = ?""", Integer.class, company.client().getId())).isEqualTo(3);
        }
    }

    @Test
    void theTotalsAreTheSumOfTheLines() {
        Company company = fixtures.company();
        fixtures.approvedTime(company, TODAY, 20, 20, 20);
        InvoiceView invoice = invoices.view(invoices.create(form(company)), fixtures.manager());
        assertThat(invoice.lines()).extracting(InvoiceView.Line::amount).containsOnly(new BigDecimal("333.33"));
        assertThat(invoice.subtotal()).isEqualTo("999.99");
        assertThat(invoice.taxAmount()).isEqualTo("180.00");
        assertThat(invoice.total()).isEqualTo("1179.99");
        assertThat(invoice.invoiceNo()).startsWith("INV-2026-");
    }

    @Test
    void voidedTimeCanBeBilledAgain() {
        Company company = fixtures.company();
        fixtures.approvedTime(company, TODAY, 60);
        Long first = invoices.create(form(company));
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> invoices.create(form(company)))
                .withMessageContaining("no approved");

        invoices.move(first, InvoiceStatus.VOID);
        Long second = invoices.create(form(company));

        CurrentUser manager = fixtures.manager();
        assertThat(invoices.view(first, manager).lines()).isEqualTo(invoices.view(second, manager).lines());
        assertThat(invoices.view(first, manager).total()).isEqualTo("1180.00");
    }

    @Test
    void onlyTheRightTimeIsBilled() {
        Company company = fixtures.company();
        Company other = fixtures.company();
        fixtures.approvedTime(other, TODAY, 60);
        fixtures.approvedTime(company, TODAY.minusDays(40), 60); // outside the period
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> invoices.create(form(company)));
        assertThat(jdbc.queryForObject("select count(*) from invoice where client_id = ?", Integer.class,
                company.client().getId())).isZero();
    }

    @Test
    void aClientSeesOnlyItsOwnIssuedInvoices() {
        Company company = fixtures.company();
        CurrentUser stranger = fixtures.company().person();
        fixtures.approvedTime(company, TODAY, 60);
        Long id = invoices.create(form(company));
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> invoices.view(id, company.person()));
        assertThat(invoices.search(null, 1, company.person()).items()).isEmpty();

        invoices.move(id, InvoiceStatus.ISSUED);
        assertThat(invoices.view(id, company.person()).total()).isEqualTo("1180.00");
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> invoices.view(id, stranger));
    }

    private static InvoiceForm form(Company company) {
        InvoiceForm form = new InvoiceForm();
        form.setClientId(company.client().getId());
        form.setPeriodStart(TODAY.withDayOfMonth(1));
        form.setPeriodEnd(TODAY);
        form.setTaxRate(new BigDecimal("18"));
        return form;
    }
}
