package com.clienthub.ticket;

import com.clienthub.assignment.Skill;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class TicketCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    /** Automatic assignment looks for this skill. Null means that any engineer can help. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Skill skill;

    protected TicketCategory() {
    }

    public TicketCategory(String name, Skill skill) {
        change(name, skill);
    }

    public final void change(String name, Skill skill) {
        this.name = name;
        this.skill = skill;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Skill getSkill() {
        return skill;
    }
}
