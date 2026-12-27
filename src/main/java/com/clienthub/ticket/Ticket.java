package com.clienthub.ticket;

import com.clienthub.client.Client;
import com.clienthub.common.Labels;
import com.clienthub.common.RuleException;
import com.clienthub.contract.Contract;
import com.clienthub.sla.BusinessClock;
import com.clienthub.sla.SlaPolicy;
import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One client request. The entity itself protects its status and its deadlines: there are no public setters. */
@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    private Contract contract;

    @ManyToOne(fetch = FetchType.LAZY)
    private TicketCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY)
    private User assignee;

    private String title;

    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TicketStatus status = TicketStatus.OPEN;

    private Instant createdAt;

    private Instant responseDueAt;

    private Instant resolutionDueAt;

    private Instant firstRespondedAt;

    private Instant pausedAt;

    private Instant resolvedAt;

    private Instant closedAt;

    /** Optimistic locking: when two requests change the same ticket, the second one fails. */
    @Version
    private long version;

    protected Ticket() {
    }

    /** The client always comes from the requester, never from a form. */
    public Ticket(User requester, Contract contract, SlaPolicy policy, TicketCategory category, String title,
                  String description, Instant now) {
        BusinessClock clock = contract.getCalendar().clock();
        this.client = requester.getClient();
        this.requester = requester;
        this.contract = contract;
        this.category = category;
        this.title = title;
        this.description = description;
        this.priority = policy.getPriority();
        this.createdAt = now;
        this.responseDueAt = clock.add(now, Duration.ofMinutes(policy.getResponseMinutes()));
        this.resolutionDueAt = clock.add(now, Duration.ofMinutes(policy.getResolutionMinutes()));
    }

    /** Gives an OPEN ticket to its first engineer and starts the work. */
    public void start(User engineer) {
        if (status != TicketStatus.OPEN) {
            throw new RuleException(assignee == null
                    ? "This ticket can't be claimed any more"
                    : "This ticket was already taken by " + assignee.getFullName());
        }
        assignee = engineer;
        status = TicketStatus.IN_PROGRESS;
    }

    public void reassign(User engineer) {
        if (status != TicketStatus.IN_PROGRESS) {
            throw new RuleException("Only a ticket in progress can move to another engineer");
        }
        if (assignee.getId().equals(engineer.getId())) {
            throw new RuleException(engineer.getFullName() + " already works on this ticket");
        }
        assignee = engineer;
    }

    /** Every move after the ticket was started. Pauses or continues the resolution deadline. */
    public void moveTo(TicketStatus target, Instant now) {
        if (status == TicketStatus.OPEN || !status.next().contains(target)) {
            throw new RuleException("A ticket can't go from " + Labels.of(status) + " to " + Labels.of(target));
        }
        switch (target) {
            case WAITING_CLIENT -> pausedAt = now;
            case RESOLVED -> {
                pausedAt = now;
                resolvedAt = now;
            }
            case IN_PROGRESS -> resume(now);
            case CLOSED -> closedAt = now;
            default -> throw new IllegalStateException("Unexpected status " + target);
        }
        status = target;
    }

    /** The working time that was left at the pause starts again now. A missed deadline stays missed. */
    private void resume(Instant now) {
        BusinessClock clock = contract.getCalendar().clock();
        Duration left = clock.between(pausedAt, resolutionDueAt);
        if (left.isPositive()) {
            resolutionDueAt = clock.add(now, left);
        }
        pausedAt = null;
        resolvedAt = null;
    }

    /** Only the first public staff comment counts as the response. */
    public void recordStaffReply(Instant now) {
        if (firstRespondedAt == null) {
            firstRespondedAt = now;
        }
    }

    public boolean isAssignedTo(Long userId) {
        return assignee != null && assignee.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public Contract getContract() {
        return contract;
    }

    public TicketCategory getCategory() {
        return category;
    }

    public User getRequester() {
        return requester;
    }

    public User getAssignee() {
        return assignee;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResponseDueAt() {
        return responseDueAt;
    }

    public Instant getResolutionDueAt() {
        return resolutionDueAt;
    }

    public Instant getFirstRespondedAt() {
        return firstRespondedAt;
    }

    public Instant getPausedAt() {
        return pausedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }
}
