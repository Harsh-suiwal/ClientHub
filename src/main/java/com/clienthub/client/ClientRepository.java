package com.clienthub.client;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ClientRepository extends BaseRepository<Client> {

    public ClientRepository() {
        super(Client.class);
    }

    public List<Client> findAll() {
        return em.createQuery("select c from Client c order by c.name", Client.class).getResultList();
    }

    public Optional<Client> findByCode(String code) {
        return em.createQuery("select c from Client c where c.code = :code", Client.class)
                .setParameter("code", code).getResultStream().findFirst();
    }

    /** Counts come from the same query, so the list does not run one query per row. */
    public Page<ClientRow> search(int page) {
        return page(em.createQuery("""
                select new com.clienthub.client.ClientRow(c.id, c.code, c.name, c.billingEmail, c.active,
                       (select count(u) from User u where u.client = c),
                       (select count(k) from Contract k where k.client = c))
                from Client c order by c.name""", ClientRow.class), count(), page);
    }
}
