package com.clienthub.project;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.time.LocalDate;

@Entity
public class Milestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Project project;

    private String name;

    private LocalDate dueOn;

    /** Null while the milestone is open. */
    private LocalDate completedOn;

    protected Milestone() {
    }

    public Milestone(Project project, String name, LocalDate dueOn) {
        this.project = project;
        this.name = name;
        this.dueOn = dueOn;
    }

    /** Completes an open milestone, or opens a completed one again. */
    public void toggle(LocalDate today) {
        completedOn = completedOn == null ? today : null;
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public String getName() {
        return name;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public LocalDate getCompletedOn() {
        return completedOn;
    }
}
