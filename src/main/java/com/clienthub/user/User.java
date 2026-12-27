package com.clienthub.user;

import com.clienthub.client.Client;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    private String passwordHash;

    private String fullName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Role role;

    /** Set only when the role is CLIENT. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;

    private boolean active = true;

    protected User() {
    }

    public User(String email, String passwordHash, String fullName, Role role, Client client) {
        this.email = email;
        this.passwordHash = passwordHash;
        change(fullName, role, client, true);
    }

    public final void change(String fullName, Role role, Client client, boolean active) {
        if ((role == Role.CLIENT) != (client != null)) {
            throw new IllegalArgumentException("Exactly the CLIENT users belong to a client company");
        }
        this.fullName = fullName;
        this.role = role;
        this.client = client;
        this.active = active;
    }

    public void changePassword(String newHash) {
        this.passwordHash = newHash;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public Client getClient() {
        return client;
    }

    public boolean isActive() {
        return active;
    }
}
