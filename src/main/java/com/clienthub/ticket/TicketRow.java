package com.clienthub.ticket;

import com.clienthub.sla.SlaState;
import java.time.Duration;
import java.time.Instant;

/** One ticket in a list or on the board. */
public record TicketRow(Long id, String title, Priority priority, TicketStatus status, String clientName,
                        String categoryName, String assigneeName, Instant createdAt, Instant responseDueAt,
                        Instant firstRespondedAt, Instant resolutionDueAt, Instant resolvedAt) {

    private static final Duration SOON = Duration.ofHours(4);

    /** The deadline that comes next: the first response while it is missing, then the resolution. */
    public Instant nextDue() {
        return firstRespondedAt == null && resolvedAt == null && responseDueAt.isBefore(resolutionDueAt)
                ? responseDueAt : resolutionDueAt;
    }

    public SlaState slaState(Instant now) {
        return switch (status) {
            case RESOLVED, CLOSED -> resolvedAt.isAfter(resolutionDueAt) ? SlaState.MISSED : SlaState.MET;
            case WAITING_CLIENT -> SlaState.PAUSED;
            case OPEN, IN_PROGRESS -> {
                if (now.isAfter(nextDue())) {
                    yield SlaState.OVERDUE;
                }
                yield now.plus(SOON).isAfter(nextDue()) ? SlaState.DUE_SOON : SlaState.ON_TRACK;
            }
        };
    }
}
