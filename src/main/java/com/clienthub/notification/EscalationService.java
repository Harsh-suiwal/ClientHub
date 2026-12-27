package com.clienthub.notification;

import com.clienthub.common.Labels;
import com.clienthub.sla.BusinessClock;
import com.clienthub.sla.Deadline;
import com.clienthub.ticket.Ticket;
import com.clienthub.ticket.TicketRepository;
import com.clienthub.ticket.TicketStatus;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import com.clienthub.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EscalationService {

    private final EscalationRepository escalations;
    private final TicketRepository tickets;
    private final UserRepository users;
    private final OutboxService outbox;
    private final Clock clock;

    public EscalationService(EscalationRepository escalations, TicketRepository tickets, UserRepository users,
                             OutboxService outbox, Clock clock) {
        this.escalations = escalations;
        this.tickets = tickets;
        this.users = users;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Long> findTicketsToCheck() {
        return escalations.findTicketsToCheck();
    }

    /** The escalation and its messages are saved in one transaction: both exist, or neither. */
    @Transactional
    public void check(Long ticketId) {
        Ticket ticket = tickets.requireWithDetails(ticketId);
        BusinessClock hours = ticket.getContract().getCalendar().clock();
        Instant now = clock.instant();
        if (ticket.getFirstRespondedAt() == null) {
            Instant due = ticket.getResponseDueAt();
            long total = hours.between(ticket.getCreatedAt(), due).toMinutes();
            report(ticket, Deadline.measure(hours, now, due, total),
                    EscalationKind.RESPONSE_WARNING, EscalationKind.RESPONSE_BREACH);
        }
        if (ticket.getStatus() == TicketStatus.OPEN || ticket.getStatus() == TicketStatus.IN_PROGRESS) {
            Instant due = ticket.getResolutionDueAt();
            long total = ticket.getContract().policy(ticket.getPriority()).map(p -> (long) p.getResolutionMinutes())
                    .orElseGet(() -> hours.between(ticket.getCreatedAt(), due).toMinutes());
            report(ticket, Deadline.measure(hours, now, due, total),
                    EscalationKind.RESOLUTION_WARNING, EscalationKind.RESOLUTION_BREACH);
        }
    }

    private void report(Ticket ticket, Deadline deadline, EscalationKind warning, EscalationKind breach) {
        if (!deadline.passed() && !deadline.nearlyDue()) {
            return;
        }
        EscalationKind kind = deadline.passed() ? breach : warning;
        if (escalations.exists(ticket.getId(), kind, deadline.dueAt())) {
            return;
        }
        escalations.save(new Escalation(ticket, kind, deadline.dueAt(), clock.instant()));
        String subject = Labels.of(kind) + " on ticket #" + ticket.getId();
        for (User manager : users.findActive(Role.MANAGER)) {
            outbox.add(manager.getEmail(), subject, ticket.getTitle());
        }
        if (ticket.getAssignee() != null) {
            outbox.add(ticket.getAssignee().getEmail(), subject, ticket.getTitle());
        }
    }
}
