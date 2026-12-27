package com.clienthub.notification;

import com.clienthub.common.BaseRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class EscalationRepository extends BaseRepository<Escalation> {

    public EscalationRepository() {
        super(Escalation.class);
    }

    /** Tickets with a running deadline whose breach was not reported yet. */
    public List<Long> findTicketsToCheck() {
        return em.createQuery("""
                select t.id from Ticket t
                where (t.firstRespondedAt is null and t.status in (OPEN, IN_PROGRESS, WAITING_CLIENT)
                       and not exists (select e from Escalation e where e.ticket = t
                                       and e.kind = RESPONSE_BREACH and e.dueAt = t.responseDueAt))
                   or (t.status in (OPEN, IN_PROGRESS)
                       and not exists (select e from Escalation e where e.ticket = t
                                       and e.kind = RESOLUTION_BREACH and e.dueAt = t.resolutionDueAt))""",
                Long.class).getResultList();
    }

    public boolean exists(Long ticketId, EscalationKind kind, Instant dueAt) {
        return em.createQuery("""
                select count(e) from Escalation e
                where e.ticket.id = :ticket and e.kind = :kind and e.dueAt = :due""", Long.class)
                .setParameter("ticket", ticketId).setParameter("kind", kind).setParameter("due", dueAt)
                .getSingleResult() > 0;
    }
}
