package com.clienthub.client;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ClientForm {

    private Long id;

    @NotBlank(message = "Enter a short code")
    @Pattern(regexp = "[A-Za-z0-9-]{2,20}", message = "Use 2 to 20 letters, digits or hyphens")
    private String code;

    @NotBlank(message = "Enter the company name")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Enter the billing email")
    @Email(message = "This is not a valid email address")
    @Size(max = 190)
    private String billingEmail;

    private boolean active = true;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBillingEmail() {
        return billingEmail;
    }

    public void setBillingEmail(String billingEmail) {
        this.billingEmail = billingEmail;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
