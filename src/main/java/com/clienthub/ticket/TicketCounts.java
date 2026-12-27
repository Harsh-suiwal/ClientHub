package com.clienthub.ticket;

/** The numbers above the ticket list. */
public record TicketCounts(long active, long overdue, long unassigned, long waiting) {
}
