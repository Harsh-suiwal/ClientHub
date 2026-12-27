package com.clienthub.project;

import com.clienthub.client.Client;
import com.clienthub.contract.Contract;
import com.clienthub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    private Contract contract;

    @ManyToOne(fetch = FetchType.LAZY)
    private User manager;

    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private ProjectStatus status;

    private LocalDate startsOn;

    private LocalDate endsOn;

    @ManyToMany
    @JoinTable(name = "project_member", joinColumns = @JoinColumn(name = "project_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> members = new HashSet<>();

    @Version
    private long version;

    protected Project() {
    }

    /** The client comes from the contract, so the two can never disagree. */
    public Project(Contract contract, User manager, String name, ProjectStatus status, LocalDate startsOn,
                   LocalDate endsOn) {
        this.contract = contract;
        this.client = contract.getClient();
        change(manager, name, status, startsOn, endsOn);
    }

    public final void change(User manager, String name, ProjectStatus status, LocalDate startsOn, LocalDate endsOn) {
        this.manager = manager;
        this.name = name;
        this.status = status;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public void addMember(User user) {
        members.add(user);
    }

    public void removeMember(Long userId) {
        members.removeIf(m -> m.getId().equals(userId));
    }

    public boolean hasMember(Long userId) {
        return members.stream().anyMatch(m -> m.getId().equals(userId));
    }

    public Long getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public Contract getContract() {
        return contract;
    }

    public User getManager() {
        return manager;
    }

    public String getName() {
        return name;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public Set<User> getMembers() {
        return members;
    }
}
