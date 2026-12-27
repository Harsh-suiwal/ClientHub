package com.clienthub.timesheet;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

@Repository
public class TimeEntryRepository extends BaseRepository<TimeEntry> {

    private static final String ROW = """
            select new com.clienthub.timesheet.TimeRow(e.id, u.fullName, t.id, p.id, coalesce(t.title, p.name),
                   coalesce(tc.name, pc.name), e.workDate, e.minutes, e.billable, e.note, e.status, e.rejectedReason)
            from TimeEntry e join e.user u left join e.ticket t left join t.client tc
                 left join e.project p left join p.client pc
            """;

    /** Approved, billable and on no invoice yet. A void invoice gives its entries back. */
    private static final String UNBILLED = """
            e.status = APPROVED and e.billable = true
            and not exists (select l.id from InvoiceLine l where l.timeEntry = e)
            """;

    /** Time that waits for an invoice, per client. */
    public record Unbilled(Long clientId, String clientName, long minutes, LocalDate first, LocalDate last) {
    }

    public TimeEntryRepository() {
        super(TimeEntry.class);
    }

    public List<TimeRow> findForUser(Long userId, LocalDate from, LocalDate to) {
        return em.createQuery(ROW + "where u.id = :user and e.workDate between :from and :to "
                + "order by e.workDate, e.id", TimeRow.class)
                .setParameter("user", userId).setParameter("from", from).setParameter("to", to).getResultList();
    }

    public Page<TimeRow> findSubmitted(int page) {
        long total = em.createQuery("select count(e) from TimeEntry e where e.status = SUBMITTED", Long.class)
                .getSingleResult();
        return page(em.createQuery(ROW + "where e.status = SUBMITTED order by u.fullName, e.workDate, e.id",
                TimeRow.class), total, page);
    }

    public List<TimeRow> recentForProject(Long projectId, int limit) {
        return em.createQuery(ROW + "where p.id = :project order by e.workDate desc, e.id desc", TimeRow.class)
                .setParameter("project", projectId).setMaxResults(limit).getResultList();
    }

    public List<TimeEntry> findEditable(Long userId, LocalDate from, LocalDate to) {
        return em.createQuery("""
                select e from TimeEntry e where e.user.id = :user and e.workDate between :from and :to
                  and e.status in (DRAFT, REJECTED)""", TimeEntry.class)
                .setParameter("user", userId).setParameter("from", from).setParameter("to", to).getResultList();
    }

    /** All minutes of one person on one date, without the entry that is being edited. */
    public long minutesOn(Long userId, LocalDate date, Long exceptId) {
        return em.createQuery("""
                select coalesce(sum(e.minutes), 0) from TimeEntry e
                where e.user.id = :user and e.workDate = :date and e.id <> :except""", Long.class)
                .setParameter("user", userId).setParameter("date", date)
                .setParameter("except", exceptId == null ? -1L : exceptId).getSingleResult();
    }

    public Map<Long, Long> minutesPerUser(Long projectId) {
        Map<Long, Long> result = new HashMap<>();
        em.createQuery("""
                select e.user.id, sum(e.minutes) from TimeEntry e where e.project.id = :project group by e.user.id""",
                Object[].class).setParameter("project", projectId).getResultList()
                .forEach(row -> result.put((Long) row[0], (Long) row[1]));
        return result;
    }

    public long approvedMinutes(Long projectId) {
        return em.createQuery("""
                select coalesce(sum(e.minutes), 0) from TimeEntry e
                where e.project.id = :project and e.status = APPROVED""", Long.class)
                .setParameter("project", projectId).getSingleResult();
    }

    public void delete(TimeEntry entry) {
        em.remove(entry);
    }

    public List<Unbilled> unbilled() {
        return em.createQuery("""
                select new com.clienthub.timesheet.TimeEntryRepository$Unbilled(c.id, c.name, sum(e.minutes),
                       min(e.workDate), max(e.workDate))
                from TimeEntry e left join e.ticket t left join e.project p
                     join Client c on c.id = coalesce(t.client.id, p.client.id)
                where """ + " " + UNBILLED + " group by c.id, c.name order by c.name", Unbilled.class).getResultList();
    }

    /**
     * SELECT ... FOR UPDATE: a second invoice for the same client waits until the first one is saved.
     * Only the time entries are locked here. The tickets and projects load in the next queries.
     */
    public List<TimeEntry> lockUnbilled(Long clientId, LocalDate from, LocalDate to) {
        return em.createQuery("select e from TimeEntry e where e.workDate between :from and :to and " + UNBILLED + """
                and (e.ticket.id in (select t.id from Ticket t where t.client.id = :client)
                     or e.project.id in (select p.id from Project p where p.client.id = :client))
                order by e.workDate, e.id""", TimeEntry.class)
                .setParameter("from", from).setParameter("to", to).setParameter("client", clientId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
    }
}
