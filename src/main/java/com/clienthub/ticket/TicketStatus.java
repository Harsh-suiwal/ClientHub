package com.clienthub.ticket;

import java.util.Set;

/** The allowed moves of a ticket. Every other move is refused. */
public enum TicketStatus {
    OPEN, IN_PROGRESS, WAITING_CLIENT, RESOLVED, CLOSED;

    public Set<TicketStatus> next() {
        return switch (this) {
            case OPEN, WAITING_CLIENT -> Set.of(IN_PROGRESS);
            case IN_PROGRESS -> Set.of(WAITING_CLIENT, RESOLVED);
            case RESOLVED -> Set.of(IN_PROGRESS, CLOSED);
            case CLOSED -> Set.of();
        };
    }

    /** The resolution deadline stands still in these states. */
    public boolean isPaused() {
        return this == WAITING_CLIENT || this == RESOLVED;
    }
}
