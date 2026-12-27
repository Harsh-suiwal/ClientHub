package com.clienthub.ticket;

import com.clienthub.sla.SlaState;
import com.clienthub.user.Role;
import java.time.Instant;
import java.util.List;

/** Everything the ticket page shows, as plain values built inside the transaction. */
public record TicketView(Long id, String title, String description, Priority priority, TicketStatus status,
                         String clientName, String contractName, String categoryName, String requesterName,
                         String assigneeName, Instant createdAt, Sla response, Sla resolution,
                         List<Comment> comments, List<Event> events, Actions actions) {

    /** One deadline with its progress bar. leftMinutes is working time. */
    public record Sla(SlaState state, Instant dueAt, int percentUsed, long leftMinutes, Instant doneAt) {
    }

    public record Comment(String author, Role role, String body, boolean internal, Instant createdAt) {
    }

    public record Event(EventType type, String actor, String detail, Instant createdAt) {
    }

    /** What this user may do now. The service checks the same rules again on every POST. */
    public record Actions(boolean claim, boolean assign, boolean comment, boolean internal,
                          List<TicketStatus> moves) {
    }
}
