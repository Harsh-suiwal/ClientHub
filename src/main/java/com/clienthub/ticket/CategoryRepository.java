package com.clienthub.ticket;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CategoryRepository extends BaseRepository<TicketCategory> {

    public record CategoryRow(Long id, String name, Long skillId, String skillName, long tickets) {
    }

    public CategoryRepository() {
        super(TicketCategory.class);
    }

    public List<TicketCategory> findAll() {
        return em.createQuery("select c from TicketCategory c order by c.name", TicketCategory.class).getResultList();
    }

    public Page<CategoryRow> list(int page) {
        List<CategoryRow> rows = em.createQuery("""
                select c.id, c.name, s.id, s.name, (select count(t) from Ticket t where t.category = c)
                from TicketCategory c left join c.skill s order by c.name""", Object[].class)
                .setFirstResult((Math.max(1, page) - 1) * Page.SIZE).setMaxResults(Page.SIZE).getResultStream()
                .map(r -> new CategoryRow((Long) r[0], (String) r[1], (Long) r[2], (String) r[3], (Long) r[4]))
                .toList();
        return new Page<>(rows, Math.max(1, page), count());
    }

    public Optional<TicketCategory> findByName(String name) {
        return em.createQuery("select c from TicketCategory c where c.name = :name", TicketCategory.class)
                .setParameter("name", name).getResultStream().findFirst();
    }

    public boolean isUsed(Long id) {
        return em.createQuery("select count(t) from Ticket t where t.category.id = :id", Long.class)
                .setParameter("id", id).getSingleResult() > 0;
    }

    public void delete(TicketCategory category) {
        em.remove(category);
    }
}
