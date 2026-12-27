package com.clienthub.assignment;

import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** How well one engineer knows one skill, from 1 to 5. */
@Entity
public class EngineerSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    private Skill skill;

    private int level;

    protected EngineerSkill() {
    }

    public EngineerSkill(User user, Skill skill, int level) {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Level goes from 1 to 5");
        }
        this.user = user;
        this.skill = skill;
        this.level = level;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Skill getSkill() {
        return skill;
    }

    public int getLevel() {
        return level;
    }
}
