package com.clienthub.common;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import java.util.List;

/** The few operations every repository needs. */
public abstract class BaseRepository<T> {

    @PersistenceContext
    protected EntityManager em;

    private final Class<T> type;

    protected BaseRepository(Class<T> type) {
        this.type = type;
    }

    /** Returns the record, or answers 404. */
    public T require(Long id) {
        T found = id == null ? null : em.find(type, id);
        if (found == null) {
            throw new NotFoundException(type.getSimpleName() + " " + id + " was not found");
        }
        return found;
    }

    public void save(T entity) {
        em.persist(entity);
    }

    public long count() {
        return em.createQuery("select count(e) from " + type.getSimpleName() + " e", Long.class).getSingleResult();
    }

    /** Sends the pending changes now, so that a database rule can answer inside the service. */
    public void flush() {
        em.flush();
    }

    protected static <R> Page<R> page(TypedQuery<R> query, long total, int number) {
        int pages = (int) Math.max(1, (total + Page.SIZE - 1) / Page.SIZE);
        int current = Math.clamp(number, 1, pages);
        List<R> items = query.setFirstResult((current - 1) * Page.SIZE).setMaxResults(Page.SIZE).getResultList();
        return new Page<>(items, current, total);
    }
}
