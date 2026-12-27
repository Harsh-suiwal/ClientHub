package com.clienthub.contract;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import com.clienthub.ticket.Priority;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ContractRepository extends BaseRepository<Contract> {

    public ContractRepository() {
        super(Contract.class);
    }

    public Page<Contract> list(int page) {
        return page(em.createQuery("select k from Contract k join fetch k.client join fetch k.calendar "
                + "order by k.client.name, k.startsOn desc", Contract.class), count(), page);
    }

    public List<Contract> findAllWithClient() {
        return em.createQuery("select k from Contract k join fetch k.client order by k.client.name, k.startsOn desc",
                Contract.class).getResultList();
    }

    /** The contract that is active today and has a policy for this priority. The newest one wins. */
    public Optional<Contract> findActive(Long clientId, Priority priority, LocalDate today) {
        return em.createQuery("""
                select k from Contract k join fetch k.calendar
                where k.client.id = :client and :today between k.startsOn and k.endsOn
                  and exists (select p from SlaPolicy p where p.contract = k and p.priority = :priority)
                order by k.startsOn desc, k.id desc""", Contract.class)
                .setParameter("client", clientId).setParameter("today", today).setParameter("priority", priority)
                .setMaxResults(1).getResultStream().findFirst();
    }
}
