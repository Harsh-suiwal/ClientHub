package com.clienthub.ticket;

import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.Instant;

@Entity
public class TicketComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    private User author;

    private String body;

    /** Internal comments are for staff only. They never reach a client page. */
    private boolean internal;

    private Instant createdAt;

    protected TicketComment() {
    }

    public TicketComment(Ticket ticket, User author, String body, boolean internal, Instant now) {
        this.ticket = ticket;
        this.author = author;
        this.body = body;
        this.internal = internal;
        this.createdAt = now;
    }
}
