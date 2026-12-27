package com.clienthub.timesheet;

import com.clienthub.common.AppTime;
import com.clienthub.common.NotFoundException;
import com.clienthub.common.Option;
import com.clienthub.common.Page;
import com.clienthub.common.RuleException;
import com.clienthub.project.Project;
import com.clienthub.project.ProjectRepository;
import com.clienthub.project.ProjectStatus;
import com.clienthub.ticket.Ticket;
import com.clienthub.ticket.TicketRepository;
import com.clienthub.ticket.TicketStatus;
import com.clienthub.user.CurrentUser;
import com.clienthub.user.User;
import com.clienthub.user.UserRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TimesheetService {

    private static final int MINUTES_PER_DAY = 1440;

    private final TimeEntryRepository entries;
    private final TicketRepository tickets;
    private final ProjectRepository projects;
    private final UserRepository users;
    private final Clock clock;

    public TimesheetService(TimeEntryRepository entries, TicketRepository tickets, ProjectRepository projects,
                            UserRepository users, Clock clock) {
        this.entries = entries;
        this.tickets = tickets;
        this.projects = projects;
        this.users = users;
        this.clock = clock;
    }

    // ---------- Engineer ----------

    /** Any day of the week works. Null means this week. */
    @Transactional(readOnly = true)
    public WeekView week(LocalDate day, CurrentUser me) {
        LocalDate today = AppTime.today(clock);
        LocalDate monday = monday(day == null ? today : day);
        List<TimeRow> rows = entries.findForUser(me.getId(), monday, monday.plusDays(6));
        List<WeekView.Day> days = IntStream.range(0, 7).mapToObj(monday::plusDays)
                .map(date -> new WeekView.Day(date, sum(rows.stream().filter(r -> r.workDate().equals(date))),
                        date.equals(today))).toList();
        return new WeekView(monday, days, rows, sum(rows.stream()), sum(rows.stream().filter(TimeRow::billable)),
                rows.stream().filter(r -> r.status().isEditable()).count());
    }

    /** The tickets and projects on which this engineer can log time. */
    @Transactional(readOnly = true)
    public List<Option> targets(CurrentUser me) {
        Stream<Option> ticketOptions = tickets.findWorkable(me.getId()).stream()
                .map(t -> new Option("T" + t.getId(), "Ticket #" + t.getId() + " " + t.getTitle()));
        Stream<Option> projectOptions = projects.findWorkable(me.getId()).stream()
                .map(p -> new Option("P" + p.getId(), "Project " + p.getName() + " (" + p.getClient().getName() + ")"));
        return Stream.concat(ticketOptions, projectOptions).toList();
    }

    @Transactional(readOnly = true)
    public TimeForm form(Long id, CurrentUser me) {
        TimeEntry entry = own(id, me);
        if (!entry.getStatus().isEditable()) {
            throw new RuleException("Submitted or approved time can't be edited");
        }
        TimeForm form = new TimeForm();
        form.setId(id);
        form.setTarget(entry.getTicket() != null ? "T" + entry.getTicket().getId() : "P" + entry.getProject().getId());
        form.setWorkDate(entry.getWorkDate());
        form.setMinutes(entry.getMinutes());
        form.setBillable(entry.isBillable());
        form.setNote(entry.getNote());
        return form;
    }

    /**
     * The first statement locks the user row. If two requests of the same person arrive together,
     * the second one waits, then counts the minutes of the first one too.
     */
    public void save(TimeForm form, CurrentUser me) {
        User user = users.lock(me.getId());
        if (form.getWorkDate().isAfter(AppTime.today(clock))) {
            throw new RuleException("You can't log time for a future date");
        }
        long already = entries.minutesOn(me.getId(), form.getWorkDate(), form.getId());
        if (already + form.getMinutes() > MINUTES_PER_DAY) {
            throw new RuleException("A day has only 1440 minutes, and " + already + " are already logged on this date");
        }
        Long targetId = Long.valueOf(form.getTarget().substring(1));
        Ticket ticket = form.getTarget().startsWith("T") ? workableTicket(targetId, me) : null;
        Project project = ticket == null ? workableProject(targetId, me) : null;
        if (form.getId() == null) {
            entries.save(new TimeEntry(user, ticket, project, form.getWorkDate(), form.getMinutes(),
                    form.isBillable(), form.getNote().trim()));
        } else {
            own(form.getId(), me).change(ticket, project, form.getWorkDate(), form.getMinutes(), form.isBillable(),
                    form.getNote().trim());
        }
    }

    public void delete(Long id, CurrentUser me) {
        TimeEntry entry = own(id, me);
        if (!entry.getStatus().isEditable()) {
            throw new RuleException("Submitted or approved time can't be deleted");
        }
        entries.delete(entry);
    }

    /** Submits every draft and rejected entry of the week. Returns how many. */
    public int submitWeek(LocalDate day, CurrentUser me) {
        LocalDate monday = monday(day);
        List<TimeEntry> open = entries.findEditable(me.getId(), monday, monday.plusDays(6));
        open.forEach(TimeEntry::submit);
        return open.size();
    }

    // ---------- Manager ----------

    @Transactional(readOnly = true)
    public Page<TimeRow> submitted(int page) {
        return entries.findSubmitted(page);
    }

    public void approve(List<Long> ids, CurrentUser me) {
        User reviewer = users.require(me.getId());
        ids.forEach(id -> entries.require(id).approve(reviewer, clock.instant()));
    }

    public void reject(Long id, String reason, CurrentUser me) {
        entries.require(id).reject(users.require(me.getId()), reason, clock.instant());
    }

    // ---------- Rules ----------

    private TimeEntry own(Long id, CurrentUser me) {
        TimeEntry entry = entries.require(id);
        if (!entry.getUser().getId().equals(me.getId())) {
            throw new NotFoundException("Time entry " + id + " belongs to someone else");
        }
        return entry;
    }

    private Ticket workableTicket(Long id, CurrentUser me) {
        Ticket ticket = tickets.require(id);
        if (!ticket.isAssignedTo(me.getId()) || ticket.getStatus() == TicketStatus.CLOSED) {
            throw new RuleException("You can log time only on open tickets that are assigned to you");
        }
        return ticket;
    }

    private Project workableProject(Long id, CurrentUser me) {
        Project project = projects.require(id);
        if (!project.hasMember(me.getId()) || project.getStatus() != ProjectStatus.ACTIVE) {
            throw new RuleException("You can log time only on active projects where you are a member");
        }
        return project;
    }

    private static LocalDate monday(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static long sum(Stream<TimeRow> rows) {
        return rows.mapToLong(TimeRow::minutes).sum();
    }
}
