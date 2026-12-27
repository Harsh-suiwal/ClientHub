package com.clienthub.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.clienthub.common.NotFoundException;
import com.clienthub.common.RuleException;
import com.clienthub.support.DatabaseTest;
import com.clienthub.support.Fixtures.Company;
import com.clienthub.user.CurrentUser;
import java.time.Instant;
import java.util.List;
import java.util.TimeZone;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.security.access.AccessDeniedException;

class TicketIT extends DatabaseTest {

    @Autowired
    private TicketService tickets;

    @Test
    void twentyEngineersClaimOneTicketAndExactlyOneSucceeds() throws Exception {
        Long ticket = fixtures.ticket(fixtures.company());
        List<CurrentUser> engineers = IntStream.range(0, 20).mapToObj(i -> fixtures.engineer()).toList();

        List<Throwable> errors = together(20, i -> tickets.claim(ticket, engineers.get(i)));

        assertThat(errors).hasSize(19).allMatch(e ->
                e instanceof ConcurrencyFailureException || e instanceof RuleException);
        assertThat(jdbc.queryForObject("""
                select count(*) from ticket_event where ticket_id = ? and event_type = 'ASSIGNED'""",
                Integer.class, ticket)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select status from ticket where id = ?", String.class, ticket))
                .isEqualTo("IN_PROGRESS");
    }

    @Test
    void timestampsAreStoredInUtc() {
        assertThat(TimeZone.getDefault().getID()).isEqualTo("Asia/Kolkata");
        Company company = fixtures.company();
        clock.set("2026-03-02T10:00");
        Long ticket = fixtures.ticket(company);
        assertThat(jdbc.queryForObject("select cast(created_at as char) from ticket where id = ?", String.class,
                ticket)).isEqualTo("2026-03-02 04:30:00.000000");
        assertThat(tickets.view(ticket, company.person()).createdAt()).isEqualTo(Instant.parse("2026-03-02T04:30:00Z"));
    }

    @Test
    void aClientSeesOnlyItsOwnCompany() {
        Company one = fixtures.company();
        Company other = fixtures.company();
        Long ticket = fixtures.ticket(one);

        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> tickets.view(ticket, other.person()));
        assertThatExceptionOfType(NotFoundException.class)
                .isThrownBy(() -> tickets.comment(ticket, comment("Hello", false), other.person()));
        assertThatExceptionOfType(NotFoundException.class)
                .isThrownBy(() -> tickets.move(ticket, TicketStatus.IN_PROGRESS, other.person()));

        // A client id in the address changes nothing
        TicketFilter filter = new TicketFilter();
        filter.setClientId(one.client().getId());
        assertThat(tickets.search(filter, 1, other.person()).items()).isEmpty();
        assertThat(tickets.search(new TicketFilter(), 1, one.person()).items()).extracting(TicketRow::id)
                .containsExactly(ticket);
    }

    @Test
    void internalCommentsAreForStaffOnly() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticketOf(company, engineer);
        tickets.comment(ticket, comment("Secret", true), engineer);
        assertThat(tickets.view(ticket, engineer).response().doneAt()).as("not a public reply").isNull();
        tickets.comment(ticket, comment("Public", false), engineer);

        assertThat(tickets.view(ticket, company.person()).comments()).extracting(TicketView.Comment::body)
                .containsExactly("Public");
        assertThat(tickets.view(ticket, engineer).comments()).hasSize(2);
        assertThat(tickets.view(ticket, engineer).response().doneAt()).isEqualTo(clock.instant());

        // A client can't write an internal comment
        tickets.comment(ticket, comment("From client", true), company.person());
        assertThat(tickets.view(ticket, company.person()).comments()).hasSize(2);
    }

    @Test
    void aClientReplyStartsTheWorkAgain() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticketOf(company, engineer);
        clock.set("2026-03-02T15:00");
        tickets.move(ticket, TicketStatus.WAITING_CLIENT, engineer); // 3 of 8 hours left
        clock.set("2026-03-03T10:00");
        tickets.comment(ticket, comment("Here it is", false), company.person());

        TicketView view = tickets.view(ticket, engineer);
        assertThat(view.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(view.resolution().leftMinutes()).isEqualTo(180);
        assertThat(view.events()).hasSize(4);
    }

    @Test
    void onlyTheRightPeopleMoveATicket() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        CurrentUser colleague = fixtures.engineer();
        Long ticket = fixtures.ticketOf(company, engineer);

        assertThatExceptionOfType(AccessDeniedException.class)
                .isThrownBy(() -> tickets.move(ticket, TicketStatus.RESOLVED, colleague));
        assertThatExceptionOfType(AccessDeniedException.class)
                .isThrownBy(() -> tickets.move(ticket, TicketStatus.RESOLVED, company.person()));
        assertThatExceptionOfType(RuleException.class)
                .isThrownBy(() -> tickets.move(ticket, TicketStatus.CLOSED, engineer));
        tickets.move(ticket, TicketStatus.RESOLVED, engineer);
        assertThatExceptionOfType(AccessDeniedException.class)
                .isThrownBy(() -> tickets.move(ticket, TicketStatus.CLOSED, engineer));
        tickets.move(ticket, TicketStatus.CLOSED, company.person());
        assertThatExceptionOfType(RuleException.class)
                .isThrownBy(() -> tickets.comment(ticket, comment("Again", false), company.person()));
    }

    @Test
    void aTicketNeedsAnActiveContract() {
        Company company = fixtures.company();
        clock.set("2027-01-04T10:00");
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> fixtures.ticket(company))
                .withMessageContaining("no active contract");
    }

    @Test
    void automaticAssignmentNeedsTheSkill() {
        Company company = fixtures.company();
        CurrentUser manager = fixtures.manager();
        fixtures.engineer(); // has no skill
        Long first = fixtures.ticket(company);
        assertThat(tickets.autoAssign(first, manager)).isEmpty();
        assertThat(tickets.view(first, manager).status()).isEqualTo(TicketStatus.OPEN);
        assertThat(jdbc.queryForObject("""
                select count(*) from outbox_message where recipient = ? and subject like 'Nobody is free%'""",
                Integer.class, manager.getUsername())).isEqualTo(1);

        CurrentUser beginner = fixtures.engineerWith(company.skill(), 1);
        CurrentUser expert = fixtures.engineerWith(company.skill(), 5);
        assertThat(tickets.autoAssign(first, manager)).hasValue(expert.getFullName());
        assertThat(tickets.autoAssign(fixtures.ticket(company), manager)).hasValue(beginner.getFullName());
    }

    @Test
    void filtersFindTheRightTickets() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        Long open = fixtures.ticket(company);
        Long mine = fixtures.ticketOf(company, engineer);
        CurrentUser me = company.person();

        TicketFilter filter = new TicketFilter();
        filter.setAssigneeId(engineer.getId());
        assertThat(ids(filter, me)).containsExactly(mine);
        filter.setAssigneeId(TicketFilter.NOBODY);
        assertThat(ids(filter, me)).containsExactly(open);

        TicketFilter overdue = new TicketFilter();
        overdue.setOverdue(true);
        assertThat(ids(overdue, me)).isEmpty();
        clock.set("2026-03-02T12:01"); // the reply was due at 12:00
        assertThat(ids(overdue, me)).containsExactlyInAnyOrder(open, mine);

        TicketFilter number = new TicketFilter();
        number.setQ("#" + mine);
        assertThat(ids(number, me)).containsExactly(mine);
    }

    private List<Long> ids(TicketFilter filter, CurrentUser me) {
        return tickets.search(filter, 1, me).items().stream().map(TicketRow::id).toList();
    }

    private static CommentForm comment(String body, boolean internal) {
        CommentForm form = new CommentForm();
        form.setBody(body);
        form.setInternal(internal);
        return form;
    }
}
