package com.clienthub.assignment;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.Page;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class SkillRepository extends BaseRepository<Skill> {

    public record SkillRow(Long id, String name, long engineers, long categories) {
    }

    public SkillRepository() {
        super(Skill.class);
    }

    public List<Skill> findAll() {
        return em.createQuery("select s from Skill s order by s.name", Skill.class).getResultList();
    }

    public Page<SkillRow> list(int page) {
        List<SkillRow> rows = em.createQuery("""
                select s.id, s.name, (select count(e) from EngineerSkill e where e.skill = s),
                       (select count(c) from TicketCategory c where c.skill = s)
                from Skill s order by s.name""", Object[].class)
                .setFirstResult((Math.max(1, page) - 1) * Page.SIZE).setMaxResults(Page.SIZE).getResultStream()
                .map(r -> new SkillRow((Long) r[0], (String) r[1], (Long) r[2], (Long) r[3])).toList();
        return new Page<>(rows, Math.max(1, page), count());
    }

    public Optional<Skill> findByName(String name) {
        return em.createQuery("select s from Skill s where s.name = :name", Skill.class)
                .setParameter("name", name).getResultStream().findFirst();
    }

    public boolean isUsed(Long id) {
        return em.createQuery("""
                select count(s) from Skill s where s.id = :id
                  and (exists (select e from EngineerSkill e where e.skill = s)
                       or exists (select c from TicketCategory c where c.skill = s))""", Long.class)
                .setParameter("id", id).getSingleResult() > 0;
    }

    public void delete(Skill skill) {
        em.remove(skill);
    }

    public List<EngineerSkill> findByEngineer(Long userId) {
        return em.createQuery("select e from EngineerSkill e where e.user.id = :user", EngineerSkill.class)
                .setParameter("user", userId).getResultList();
    }

    public void saveEngineerSkill(EngineerSkill engineerSkill) {
        em.persist(engineerSkill);
    }

    public void deleteByEngineer(Long userId) {
        em.createQuery("delete from EngineerSkill e where e.user.id = :user").setParameter("user", userId)
                .executeUpdate();
    }
}
