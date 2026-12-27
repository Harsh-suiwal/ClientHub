package com.clienthub.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.clienthub.support.DatabaseTest;
import com.clienthub.support.Fixtures.Company;
import com.clienthub.ticket.TicketService;
import com.clienthub.ticket.TicketStatus;
import com.clienthub.user.CurrentUser;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class NotificationIT extends DatabaseTest {

    @Autowired
    private NotificationJobs jobs;

    @Autowired
    private EscalationService escalations;

    @Autowired
    private OutboxService outbox;

    @Autowired
    private TicketService tickets;

    @Test
    void runningTheJobTwiceCreatesOneEscalation() {
        CurrentUser manager = fixtures.manager();
        Long ticket = fixtures.ticket(fixtures.company());

        clock.set("2026-03-02T11:30"); // 90 of 120 minutes used
        jobs.checkDeadlines();
        assertThat(kinds(ticket)).isEmpty();

        clock.set("2026-03-02T11:36"); // 80%
        jobs.checkDeadlines();
        jobs.checkDeadlines();
        assertThat(kinds(ticket)).containsExactly("RESPONSE_WARNING");
        assertThat(jdbc.queryForObject("select count(*) from outbox_message where recipient = ? and subject = ?",
                Integer.class, manager.getUsername(), "Response warning on ticket #" + ticket)).isEqualTo(1);

        clock.set("2026-03-02T18:01");
        jobs.checkDeadlines();
        jobs.checkDeadlines();
        assertThat(kinds(ticket)).containsExactlyInAnyOrder("RESPONSE_WARNING", "RESPONSE_BREACH", "RESOLUTION_BREACH");
    }

    @Test
    void aPausedTicketGetsNoResolutionEscalation() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticketOf(company, engineer);
        tickets.move(ticket, TicketStatus.WAITING_CLIENT, engineer);
        clock.set("2026-03-04T10:00");
        jobs.checkDeadlines();
        assertThat(kinds(ticket)).containsExactly("RESPONSE_BREACH");
    }

    @Test
    void emailRetriesStopAfterFiveAttempts() {
        jdbc.update("update outbox_message set status = 'SENT' where status = 'PENDING'");
        String subject = "Never arrives " + System.nanoTime();
        outbox.add("someone@x.test", subject, "Text");
        AtomicInteger calls = new AtomicInteger();
        NotificationJobs failing = new NotificationJobs(escalations, outbox, (recipient, title, body) -> {
            calls.incrementAndGet();
            throw new IllegalStateException("The mail server is down");
        });
        failing.sendMail();
        failing.sendMail(); // too early for the next attempt
        assertThat(calls).hasValue(1);
        for (int i = 0; i < 10; i++) {
            clock.set(clock.instant().plus(Duration.ofMinutes(10)));
            failing.sendMail();
        }
        assertThat(calls).hasValue(5);
        assertThat(jdbc.queryForMap("select status, attempts from outbox_message where subject = ?", subject))
                .containsEntry("status", "FAILED").containsEntry("attempts", 5);
    }

    private List<String> kinds(Long ticket) {
        return jdbc.queryForList("select kind from escalation where ticket_id = ?", String.class, ticket);
    }
}
