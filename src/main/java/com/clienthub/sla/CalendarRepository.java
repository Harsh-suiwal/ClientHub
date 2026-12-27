package com.clienthub.sla;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CalendarRepository extends BaseRepository<BusinessCalendar> {

    public CalendarRepository() {
        super(BusinessCalendar.class);
    }

    public List<BusinessCalendar> findAll() {
        return em.createQuery("select c from BusinessCalendar c order by c.name", BusinessCalendar.class)
                .getResultList();
    }

    /** Hours and holidays load in batches of 50 (hibernate.default_batch_fetch_size), not one query per row. */
    public Page<BusinessCalendar> list(int page) {
        return page(em.createQuery("select c from BusinessCalendar c order by c.name", BusinessCalendar.class),
                count(), page);
    }

    public Optional<BusinessCalendar> findByName(String name) {
        return em.createQuery("select c from BusinessCalendar c where c.name = :name", BusinessCalendar.class)
                .setParameter("name", name).getResultStream().findFirst();
    }
}
