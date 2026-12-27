package com.clienthub.timesheet;

import com.clienthub.common.RuleException;
import com.clienthub.project.Project;
import com.clienthub.ticket.Ticket;
import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Work on one day, for exactly one ticket or one project. */
@Entity
public class TimeEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY)
    private Project project;

    private LocalDate workDate;

    private int minutes;

    private boolean billable;

    private String note;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private TimeStatus status = TimeStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    private Instant reviewedAt;

    private String rejectedReason;

    @Version
    private long version;

    protected TimeEntry() {
    }

    public TimeEntry(User user, Ticket ticket, Project project, LocalDate workDate, int minutes, boolean billable,
                     String note) {
        this.user = user;
        change(ticket, project, workDate, minutes, billable, note);
    }

    /** Rejected time becomes a draft again when it is edited. */
    public final void change(Ticket ticket, Project project, LocalDate workDate, int minutes, boolean billable,
                             String note) {
        if (!status.isEditable()) {
            throw new RuleException("Submitted or approved time can't be edited");
        }
        if ((ticket == null) == (project == null)) {
            throw new IllegalArgumentException("Time belongs to exactly one ticket or project");
        }
        this.ticket = ticket;
        this.project = project;
        this.workDate = workDate;
        this.minutes = minutes;
        this.billable = billable;
        this.note = note;
        this.status = TimeStatus.DRAFT;
    }

    public void submit() {
        if (!status.isEditable()) {
            throw new RuleException("This time was already submitted");
        }
        status = TimeStatus.SUBMITTED;
        rejectedReason = null;
    }

    public void approve(User reviewer, Instant now) {
        review(reviewer, now);
        status = TimeStatus.APPROVED;
    }

    public void reject(User reviewer, String reason, Instant now) {
        review(reviewer, now);
        status = TimeStatus.REJECTED;
        rejectedReason = reason;
    }

    private void review(User reviewer, Instant now) {
        if (status != TimeStatus.SUBMITTED) {
            throw new RuleException("Only submitted time can be reviewed. Someone may have reviewed it already.");
        }
        if (reviewer.getId().equals(user.getId())) {
            throw new RuleException("Nobody can review their own time");
        }
        reviewedBy = reviewer;
        reviewedAt = now;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public Project getProject() {
        return project;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public int getMinutes() {
        return minutes;
    }

    public boolean isBillable() {
        return billable;
    }

    public String getNote() {
        return note;
    }

    public TimeStatus getStatus() {
        return status;
    }

    public String getRejectedReason() {
        return rejectedReason;
    }
}
