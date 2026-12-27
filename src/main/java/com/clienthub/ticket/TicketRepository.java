package com.clienthub.ticket;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

@Repository
public class TicketRepository extends BaseRepository<Ticket> {

    private static final String ROW = """
            select new com.clienthub.ticket.TicketRow(t.id, t.title, t.priority, t.status, c.name, g.name, a.fullName,
                   t.createdAt, t.responseDueAt, t.firstRespondedAt, t.resolutionDueAt, t.resolvedAt)
            from Ticket t join t.client c join t.category g left join t.assignee a""";

    private static final String NEWEST_FIRST = " order by t.createdAt desc, t.id desc";

    static final String OVERDUE = """
            (t.status in (OPEN, IN_PROGRESS)
             and (t.resolutionDueAt < :now or (t.firstRespondedAt is null and t.responseDueAt < :now)))""";

    public TicketRepository() {
        super(Ticket.class);
    }

    /** Loads the ticket with the records that its page shows, in one query. */
    public Ticket requireWithDetails(Long id) {
        return em.createQuery("""
                select t from Ticket t join fetch t.client join fetch t.contract k join fetch k.calendar
                join fetch t.category join fetch t.requester left join fetch t.assignee
                where t.id = :id""", Ticket.class).setParameter("id", id).getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Ticket " + id + " was not found"));
    }

    /**
     * Two steps: find the ids of the page with the index on created_at, then read only these tickets with their
     * names. With all joins in one query, MySQL read and sorted every ticket first. See docs/PERFORMANCE.md.
     */
    public Page<TicketRow> search(TicketFilter filter, Instant now, int page) {
        Map<String, Object> values = new HashMap<>();
        String where = where(filter, now, values);
        TypedQuery<Long> count = em.createQuery("select count(t) from Ticket t" + where, Long.class);
        TypedQuery<Long> ids = em.createQuery("select t.id from Ticket t" + where + NEWEST_FIRST, Long.class);
        values.forEach(count::setParameter);
        values.forEach(ids::setParameter);
        Page<Long> found = page(ids, count.getSingleResult(), page);
        List<TicketRow> rows = em.createQuery(ROW + " where t.id in (:ids)" + NEWEST_FIRST, TicketRow.class)
                .setParameter("ids", found.items()).getResultList();
        return new Page<>(rows, found.number(), found.total());
    }

    /** Cards for the board, most urgent first. Closed tickets are not on the board. */
    public List<TicketRow> board(TicketFilter filter, Instant now, int limit) {
        Map<String, Object> values = new HashMap<>();
        String where = where(filter, now, values);
        TypedQuery<TicketRow> rows = em.createQuery(ROW + (where.isEmpty() ? " where " : where + " and ")
                + "t.status <> CLOSED order by t.resolutionDueAt", TicketRow.class);
        values.forEach(rows::setParameter);
        return rows.setMaxResults(limit).getResultList();
    }

    /** Pass null for all clients. */
    public TicketCounts counts(Long clientId, Instant now) {
        Object[] row = em.createQuery("""
                select count(t), coalesce(sum(case when %s then 1 else 0 end), 0),
                       coalesce(sum(case when t.assignee is null then 1 else 0 end), 0),
                       coalesce(sum(case when t.status = WAITING_CLIENT then 1 else 0 end), 0)
                from Ticket t where t.status in (OPEN, IN_PROGRESS, WAITING_CLIENT)
                  and (:client is null or t.client.id = :client)""".formatted(OVERDUE), Object[].class)
                .setParameter("now", now).setParameter("client", clientId).getSingleResult();
        return new TicketCounts(number(row[0]), number(row[1]), number(row[2]), number(row[3]));
    }

    public List<TicketView.Comment> comments(Long ticketId, boolean withInternal) {
        return em.createQuery("""
                select new com.clienthub.ticket.TicketView$Comment(a.fullName, a.role, c.body, c.internal, c.createdAt)
                from TicketComment c join c.author a
                where c.ticket.id = :ticket and (c.internal = false or :withInternal = true)
                order by c.createdAt, c.id""", TicketView.Comment.class)
                .setParameter("ticket", ticketId).setParameter("withInternal", withInternal).getResultList();
    }

    public List<TicketView.Event> events(Long ticketId) {
        return em.createQuery("""
                select new com.clienthub.ticket.TicketView$Event(e.eventType, a.fullName, e.detail, e.createdAt)
                from TicketEvent e join e.actor a where e.ticket.id = :ticket
                order by e.createdAt desc, e.id desc""", TicketView.Event.class)
                .setParameter("ticket", ticketId).getResultList();
    }

    public void saveComment(TicketComment comment) {
        em.persist(comment);
    }

    public void saveEvent(TicketEvent event) {
        em.persist(event);
    }

    /** Tickets on which this engineer can log time. */
    public List<Ticket> findWorkable(Long engineerId) {
        return em.createQuery("""
                select t from Ticket t join fetch t.client
                where t.assignee.id = :engineer and t.status <> CLOSED order by t.id desc""", Ticket.class)
                .setParameter("engineer", engineerId).getResultList();
    }

    /** Only the SQL text depends on the filter. The values are always parameters. */
    private static String where(TicketFilter filter, Instant now, Map<String, Object> values) {
        StringBuilder where = new StringBuilder();
        if (filter.getQ() != null && !filter.getQ().isBlank()) {
            String text = filter.getQ().trim().replaceFirst("^#", "");
            if (text.matches("\\d{1,15}")) {
                add(where, "t.id = :number");
                values.put("number", Long.valueOf(text));
            } else {
                add(where, "t.title like :text");
                values.put("text", "%" + text + "%");
            }
        }
        if (filter.getStatus() != null) {
            add(where, "t.status = :status");
            values.put("status", filter.getStatus());
        }
        if (filter.getPriority() != null) {
            add(where, "t.priority = :priority");
            values.put("priority", filter.getPriority());
        }
        if (filter.getClientId() != null) {
            add(where, "t.client.id = :client");
            values.put("client", filter.getClientId());
        }
        if (filter.getAssigneeId() != null) {
            if (filter.getAssigneeId() == TicketFilter.NOBODY) {
                add(where, "t.assignee is null");
            } else {
                add(where, "t.assignee.id = :assignee");
                values.put("assignee", filter.getAssigneeId());
            }
        }
        if (filter.isOverdue()) {
            add(where, OVERDUE);
            values.put("now", now);
        }
        return where.toString();
    }

    private static void add(StringBuilder where, String condition) {
        where.append(where.isEmpty() ? " where " : " and ").append(condition);
    }

    private static long number(Object value) {
        return ((Number) value).longValue();
    }
}
