package com.clienthub.project;

import com.clienthub.common.BaseRepository;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import jakarta.persistence.TypedQuery;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class ProjectRepository extends BaseRepository<Project> {

    /** With a member id, only that person's projects. With null, all projects. */
    private static final String VISIBLE =
            " where (:member is null or exists (select m.id from p.members m where m.id = :member))"
            + " and (:status is null or p.status = :status)";

    public ProjectRepository() {
        super(Project.class);
    }

    public Page<ProjectRow> search(Long memberId, ProjectStatus status, int page) {
        TypedQuery<Long> count = em.createQuery("select count(p) from Project p" + VISIBLE, Long.class);
        TypedQuery<ProjectRow> rows = em.createQuery("""
                select new com.clienthub.project.ProjectRow(p.id, p.name, c.name, g.fullName, p.status, p.startsOn,
                       p.endsOn, (select count(u) from p.members u),
                       (select count(s) from Milestone s where s.project = p),
                       (select count(s) from Milestone s where s.project = p and s.completedOn is not null))
                from Project p join p.client c join p.manager g""" + VISIBLE
                + " order by p.endsOn desc, p.id desc", ProjectRow.class);
        count.setParameter("member", memberId).setParameter("status", status);
        rows.setParameter("member", memberId).setParameter("status", status);
        return page(rows, count.getSingleResult(), page);
    }

    public Project requireWithDetails(Long id) {
        return em.createQuery("""
                select p from Project p join fetch p.client join fetch p.contract join fetch p.manager
                left join fetch p.members where p.id = :id""", Project.class)
                .setParameter("id", id).getResultStream().findFirst()
                .orElseThrow(() -> new NotFoundException("Project " + id + " was not found"));
    }

    /** Active projects on which this person can log time. */
    public List<Project> findWorkable(Long memberId) {
        return em.createQuery("""
                select p from Project p join fetch p.client join p.members m
                where m.id = :member and p.status = ACTIVE order by p.name""", Project.class)
                .setParameter("member", memberId).getResultList();
    }

    public List<Milestone> milestones(Long projectId) {
        return em.createQuery("select s from Milestone s where s.project.id = :project order by s.dueOn, s.id",
                Milestone.class).setParameter("project", projectId).getResultList();
    }

    public void saveMilestone(Milestone milestone) {
        em.persist(milestone);
    }

    public Milestone requireMilestone(Long projectId, Long id) {
        Milestone milestone = em.find(Milestone.class, id);
        if (milestone == null || !milestone.getProject().getId().equals(projectId)) {
            throw new NotFoundException("Milestone " + id + " was not found in project " + projectId);
        }
        return milestone;
    }
}
