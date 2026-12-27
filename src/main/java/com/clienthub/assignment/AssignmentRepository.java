package com.clienthub.assignment;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class AssignmentRepository {

    @PersistenceContext
    private EntityManager em;

    /** Active engineers with their number of IN_PROGRESS tickets. */
    public List<EngineerCandidate> findAll() {
        return em.createQuery("""
                select u.id, u.fullName, 0,
                       (select count(t) from Ticket t where t.assignee = u and t.status = IN_PROGRESS)
                from User u where u.role = ENGINEER and u.active = true order by u.fullName""", Object[].class)
                .getResultStream().map(AssignmentRepository::candidate).toList();
    }

    /** The same, but only engineers who have this skill. */
    public List<EngineerCandidate> findBySkill(Long skillId) {
        return em.createQuery("""
                select u.id, u.fullName, e.level,
                       (select count(t) from Ticket t where t.assignee = u and t.status = IN_PROGRESS)
                from EngineerSkill e join e.user u
                where e.skill.id = :skill and u.role = ENGINEER and u.active = true
                order by u.fullName""", Object[].class)
                .setParameter("skill", skillId)
                .getResultStream().map(AssignmentRepository::candidate).toList();
    }

    private static EngineerCandidate candidate(Object[] row) {
        return new EngineerCandidate((Long) row[0], (String) row[1], (Integer) row[2], (Long) row[3]);
    }
}
