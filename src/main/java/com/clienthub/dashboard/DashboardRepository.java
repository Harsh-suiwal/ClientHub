package com.clienthub.dashboard;

import com.clienthub.ticket.Priority;
import com.clienthub.ticket.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

/** Read-only queries. Each one groups in the database, so the page stays fast with many tickets. */
@Repository
public class DashboardRepository {

    @PersistenceContext
    private EntityManager em;

    public List<DashboardView.AgeRow> ages(Instant day, Instant threeDays, Instant week) {
        return em.createQuery("""
                select t.priority,
                       sum(case when t.createdAt >= :day then 1 else 0 end),
                       sum(case when t.createdAt < :day and t.createdAt >= :three then 1 else 0 end),
                       sum(case when t.createdAt < :three and t.createdAt >= :week then 1 else 0 end),
                       sum(case when t.createdAt < :week then 1 else 0 end)
                from Ticket t where t.status in (OPEN, IN_PROGRESS, WAITING_CLIENT) group by t.priority""",
                Object[].class).setParameter("day", day).setParameter("three", threeDays).setParameter("week", week)
                .getResultStream().map(r -> new DashboardView.AgeRow((Priority) r[0], number(r[1]), number(r[2]),
                        number(r[3]), number(r[4]))).toList();
    }

    public DashboardView.OnTime onTime(Instant from, Instant to) {
        Object[] row = em.createQuery("""
                select coalesce(sum(case when t.resolvedAt <= t.resolutionDueAt then 1 else 0 end), 0), count(t)
                from Ticket t where t.resolvedAt >= :from and t.resolvedAt < :to""", Object[].class)
                .setParameter("from", from).setParameter("to", to).getSingleResult();
        return new DashboardView.OnTime(number(row[0]), number(row[1]));
    }

    /** The newest answered tickets with their calendars, for the average response time. */
    public List<Ticket> answeredSince(Instant from, int limit) {
        return em.createQuery("""
                select t from Ticket t join fetch t.contract k join fetch k.calendar
                where t.firstRespondedAt is not null and t.createdAt >= :from order by t.createdAt desc""",
                Ticket.class).setParameter("from", from).setMaxResults(limit).getResultList();
    }

    public List<Instant> createdSince(Instant from) {
        return em.createQuery("select t.createdAt from Ticket t where t.createdAt >= :from", Instant.class)
                .setParameter("from", from).getResultList();
    }

    /** Billable minutes and all minutes. */
    public long[] minutesSince(LocalDate from) {
        Object[] row = em.createQuery("""
                select coalesce(sum(case when e.billable = true then e.minutes else 0 end), 0),
                       coalesce(sum(e.minutes), 0)
                from TimeEntry e where e.workDate >= :from""", Object[].class)
                .setParameter("from", from).getSingleResult();
        return new long[]{number(row[0]), number(row[1])};
    }

    public List<DashboardView.Unpaid> unpaid() {
        return em.createQuery("""
                select c.name, sum(i.total), count(i) from Invoice i join i.client c
                where i.status = ISSUED group by c.id, c.name order by sum(i.total) desc""", Object[].class)
                .getResultStream()
                .map(r -> new DashboardView.Unpaid((String) r[0], (BigDecimal) r[1], number(r[2]))).toList();
    }

    private static long number(Object value) {
        return ((Number) value).longValue();
    }
}
