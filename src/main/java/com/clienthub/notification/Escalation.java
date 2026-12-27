package com.clienthub.notification;

import com.clienthub.ticket.Ticket;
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

/** A warning or a breach that was already reported. Unique per ticket, kind and deadline. */
@Entity
public class Escalation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ticket ticket;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EscalationKind kind;

    private Instant dueAt;

    private Instant createdAt;

    protected Escalation() {
    }

    public Escalation(Ticket ticket, EscalationKind kind, Instant dueAt, Instant now) {
        this.ticket = ticket;
        this.kind = kind;
        this.dueAt = dueAt;
        this.createdAt = now;
    }
}
