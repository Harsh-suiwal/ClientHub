package com.clienthub.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.clienthub.invoice.InvoiceForm;
import com.clienthub.invoice.InvoiceService;
import com.clienthub.invoice.InvoiceStatus;
import com.clienthub.support.DatabaseTest;
import com.clienthub.support.Fixtures.Company;
import com.clienthub.user.CurrentUser;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

class SecurityIT extends DatabaseTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private InvoiceService invoices;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    /** One letter per role that may open the page: Client, Engineer, Manager, Admin. */
    @ParameterizedTest(name = "{0} is for {1}")
    @CsvSource({
            "/tickets, CEM", "/tickets/new, C", "/projects, EM", "/projects/new, M", "/timesheets, E",
            "/timesheets/review, M", "/invoices, CM", "/invoices/new, M", "/dashboard, M", "/admin/users, A",
            "/admin/users/new, A", "/admin/clients, A", "/admin/contracts, A", "/admin/calendars, A",
            "/admin/skills, A", "/admin/categories, A"})
    void eachRoleSeesOnlyItsPages(String path, String roles) throws Exception {
        CurrentUser[] people = {fixtures.company().person(), fixtures.engineer(), fixtures.manager(), fixtures.admin()};
        for (int i = 0; i < people.length; i++) {
            boolean allowed = roles.indexOf("CEMA".charAt(i)) >= 0;
            mvc.perform(get(path).with(user(people[i]))).andExpect(status().is(allowed ? 200 : 403));
        }
        mvc.perform(get(path)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void aPostWithoutACsrfTokenIsRefused() throws Exception {
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticket(fixtures.company());
        mvc.perform(post("/tickets/" + ticket + "/claim").with(user(engineer))).andExpect(status().isForbidden());
        mvc.perform(post("/tickets/" + ticket + "/claim").with(user(engineer)).with(csrf()))
                .andExpect(redirectedUrl("/tickets/" + ticket));
        mvc.perform(post("/logout").with(user(engineer))).andExpect(status().isForbidden());
    }

    @Test
    void anotherCompanyGets404ForTicketInvoiceAndPdf() throws Exception {
        Company company = fixtures.company();
        CurrentUser stranger = fixtures.company().person();
        Long ticket = fixtures.ticket(company);
        fixtures.approvedTime(company, LocalDate.of(2026, 3, 2), 60);
        InvoiceForm form = new InvoiceForm();
        form.setClientId(company.client().getId());
        form.setPeriodStart(LocalDate.of(2026, 3, 1));
        form.setPeriodEnd(LocalDate.of(2026, 3, 2));
        Long invoice = invoices.create(form);
        invoices.move(invoice, InvoiceStatus.ISSUED);

        String[] paths = {"/tickets/" + ticket, "/invoices/" + invoice, "/invoices/" + invoice + "/pdf"};
        for (String path : paths) {
            mvc.perform(get(path).with(user(stranger))).andExpect(status().isNotFound());
            mvc.perform(get(path).with(user(company.person()))).andExpect(status().isOk());
        }
        mvc.perform(get("/invoices/" + invoice + "/pdf").with(user(company.person())))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF));
        mvc.perform(get("/tickets/999999999").with(user(stranger))).andExpect(status().isNotFound());
        mvc.perform(get("/tickets/abc").with(user(stranger))).andExpect(status().isNotFound());
    }

    @Test
    void aSecondClaimGets409() throws Exception {
        Long ticket = fixtures.ticketOf(fixtures.company(), fixtures.engineer());
        mvc.perform(post("/tickets/" + ticket + "/claim").with(user(fixtures.engineer())).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongInputShowsTheFormAgain() throws Exception {
        mvc.perform(post("/tickets").with(user(fixtures.company().person())).with(csrf()).param("title", " "))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "title", "description", "categoryId", "priority"));
    }

    @Test
    void theClientComesFromTheLoginAndNotFromTheForm() throws Exception {
        Company company = fixtures.company();
        Company other = fixtures.company();
        mvc.perform(post("/tickets").with(user(company.person())).with(csrf()).param("title", "Mine")
                .param("description", "Text").param("categoryId", company.category().getId().toString())
                .param("priority", "HIGH").param("clientId", other.client().getId().toString()))
                .andExpect(status().is3xxRedirection());
        assertThat(jdbc.queryForObject(
                "select count(*) from ticket where client_id = ?", Integer.class, other.client().getId())).isZero();
    }
}
