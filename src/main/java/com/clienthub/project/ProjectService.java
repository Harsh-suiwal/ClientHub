package com.clienthub.project;

import com.clienthub.common.AppTime;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import com.clienthub.contract.ContractRepository;
import com.clienthub.timesheet.TimeEntryRepository;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import com.clienthub.user.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProjectService {

    private static final int RECENT = 10;

    private final ProjectRepository projects;
    private final ContractRepository contracts;
    private final UserRepository users;
    private final TimeEntryRepository timeEntries;
    private final Clock clock;

    public ProjectService(ProjectRepository projects, ContractRepository contracts, UserRepository users,
                          TimeEntryRepository timeEntries, Clock clock) {
        this.projects = projects;
        this.contracts = contracts;
        this.users = users;
        this.timeEntries = timeEntries;
        this.clock = clock;
    }

    /** Engineers see only their own projects. */
    @Transactional(readOnly = true)
    public Page<ProjectRow> search(ProjectStatus status, int page, CurrentUser me) {
        return projects.search(me.isEngineer() ? me.getId() : null, status, page);
    }

    @Transactional(readOnly = true)
    public ProjectView view(Long id, CurrentUser me) {
        Project p = projects.requireWithDetails(id);
        if (me.isEngineer() && !p.hasMember(me.getId())) {
            throw new NotFoundException("User " + me.getId() + " is not a member of project " + id);
        }
        LocalDate today = AppTime.today(clock);
        Map<Long, Long> minutes = timeEntries.minutesPerUser(id);
        List<ProjectView.Member> members = p.getMembers().stream()
                .sorted(Comparator.comparing(User::getFullName))
                .map(m -> new ProjectView.Member(m.getId(), m.getFullName(), minutes.getOrDefault(m.getId(), 0L)))
                .toList();
        List<ProjectView.MilestoneRow> milestones = projects.milestones(id).stream()
                .map(s -> new ProjectView.MilestoneRow(s.getId(), s.getName(), s.getDueOn(), s.getCompletedOn(),
                        s.getCompletedOn() == null && s.getDueOn().isBefore(today))).toList();
        return new ProjectView(id, p.getName(), p.getClient().getName(), p.getContract().getName(),
                p.getContract().getHourlyRate(), p.getManager().getFullName(), p.getStatus(), p.getStartsOn(),
                p.getEndsOn(), members, milestones, timeEntries.recentForProject(id, RECENT),
                minutes.values().stream().mapToLong(Long::longValue).sum(), timeEntries.approvedMinutes(id));
    }

    @Transactional(readOnly = true)
    public ProjectForm form(Long id) {
        Project project = projects.require(id);
        ProjectForm form = new ProjectForm();
        form.setId(id);
        form.setName(project.getName());
        form.setContractId(project.getContract().getId());
        form.setManagerId(project.getManager().getId());
        form.setStatus(project.getStatus());
        form.setStartsOn(project.getStartsOn());
        form.setEndsOn(project.getEndsOn());
        return form;
    }

    public Long save(ProjectForm form) {
        User manager = users.require(form.getManagerId());
        if (manager.getRole() != Role.MANAGER) {
            throw new RuleException("The responsible person must be a manager");
        }
        if (form.getId() == null) {
            Project project = new Project(contracts.require(form.getContractId()), manager, form.getName().trim(),
                    form.getStatus(), form.getStartsOn(), form.getEndsOn());
            projects.save(project);
            return project.getId();
        }
        Project project = projects.require(form.getId());
        if (!project.getContract().getId().equals(form.getContractId())) {
            throw new RuleException("A project can't move to another contract, because its time is billed there");
        }
        project.change(manager, form.getName().trim(), form.getStatus(), form.getStartsOn(), form.getEndsOn());
        return project.getId();
    }

    public void addMember(Long id, Long userId) {
        User user = users.require(userId);
        if (user.getRole() != Role.ENGINEER || !user.isActive()) {
            throw new RuleException("Only active engineers can join a project");
        }
        projects.require(id).addMember(user);
    }

    public void removeMember(Long id, Long userId) {
        projects.require(id).removeMember(userId);
    }

    public void addMilestone(Long id, String name, LocalDate dueOn) {
        projects.saveMilestone(new Milestone(projects.require(id), name, dueOn));
    }

    public void toggleMilestone(Long id, Long milestoneId) {
        projects.requireMilestone(id, milestoneId).toggle(AppTime.today(clock));
    }
}
