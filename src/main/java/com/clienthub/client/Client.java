package com.clienthub.client;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A company that buys support and project work. */
@Entity
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;

    private String name;

    private String billingEmail;

    private boolean active = true;

    protected Client() {
    }

    public Client(String code, String name, String billingEmail) {
        change(code, name, billingEmail, true);
    }

    public final void change(String code, String name, String billingEmail, boolean active) {
        this.code = code;
        this.name = name;
        this.billingEmail = billingEmail;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getBillingEmail() {
        return billingEmail;
    }

    public boolean isActive() {
        return active;
    }
}
