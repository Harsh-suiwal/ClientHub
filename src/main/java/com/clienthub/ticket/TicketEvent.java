package com.clienthub.ticket;

import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One line of ticket history. Rows are only added, never changed. */
@Entity
public class TicketEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    private User actor;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EventType eventType;

    private String detail;

    private Instant createdAt;

    protected TicketEvent() {
    }

    public TicketEvent(Ticket ticket, User actor, EventType eventType, String detail, Instant now) {
        this.ticket = ticket;
        this.actor = actor;
        this.eventType = eventType;
        this.detail = detail;
        this.createdAt = now;
    }
}
