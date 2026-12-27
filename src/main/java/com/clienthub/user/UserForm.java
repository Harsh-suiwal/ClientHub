package com.clienthub.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.Map;

public class UserForm {

    private Long id;

    @NotBlank(message = "Enter an email address")
    @Email(message = "This is not a valid email address")
    @Size(max = 190)
    private String email;

    @NotBlank(message = "Enter the full name")
    @Size(max = 120)
    private String fullName;

    @NotNull(message = "Choose a role")
    private Role role;

    private Long clientId;

    private boolean active = true;

    /** Required for a new user. Empty on an existing user keeps the old password. */
    @Size(max = 72, message = "Use at most 72 characters")
    private String password;

    /** Skill id to level. 0 means that the engineer does not have the skill. */
    private Map<Long, Integer> skillLevels = new LinkedHashMap<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Map<Long, Integer> getSkillLevels() {
        return skillLevels;
    }

    public void setSkillLevels(Map<Long, Integer> skillLevels) {
        this.skillLevels = skillLevels;
    }
}
