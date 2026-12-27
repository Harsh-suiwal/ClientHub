package com.clienthub.notification;

import com.clienthub.common.BaseRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class OutboxRepository extends BaseRepository<OutboxMessage> {

    public OutboxRepository() {
        super(OutboxMessage.class);
    }

    public List<OutboxMessage> findDue(Instant now, int limit) {
        return em.createQuery("""
                select m from OutboxMessage m where m.status = PENDING and m.nextAttemptAt <= :now
                order by m.nextAttemptAt, m.id""", OutboxMessage.class)
                .setParameter("now", now).setMaxResults(limit).getResultList();
    }
}
