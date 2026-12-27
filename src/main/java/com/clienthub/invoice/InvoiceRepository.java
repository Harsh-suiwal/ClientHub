package com.clienthub.invoice;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import jakarta.persistence.TypedQuery;
import java.util.Collection;
import org.springframework.stereotype.Repository;

@Repository
public class InvoiceRepository extends BaseRepository<Invoice> {

    private static final String WHERE =
            " where i.status in :statuses and (:client is null or i.client.id = :client)";

    public InvoiceRepository() {
        super(Invoice.class);
    }

    /** Pass null as client for all clients. */
    public Page<InvoiceRow> search(Long clientId, Collection<InvoiceStatus> statuses, int page) {
        TypedQuery<Long> count = em.createQuery("select count(i) from Invoice i" + WHERE, Long.class);
        TypedQuery<InvoiceRow> rows = em.createQuery("""
                select new com.clienthub.invoice.InvoiceRow(i.id, i.invoiceNo, c.name, i.periodStart, i.periodEnd,
                       i.status, i.total, i.createdAt)
                from Invoice i join i.client c""" + WHERE + " order by i.id desc", InvoiceRow.class);
        count.setParameter("statuses", statuses).setParameter("client", clientId);
        rows.setParameter("statuses", statuses).setParameter("client", clientId);
        return page(rows, count.getSingleResult(), page);
    }

    public Invoice requireWithLines(Long id) {
        return em.createQuery("""
                select i from Invoice i join fetch i.client left join fetch i.lines where i.id = :id""", Invoice.class)
                .setParameter("id", id).getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Invoice " + id + " was not found"));
    }
}
