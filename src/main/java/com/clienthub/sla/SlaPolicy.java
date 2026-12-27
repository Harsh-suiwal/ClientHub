package com.clienthub.sla;

import com.clienthub.contract.Contract;
import com.clienthub.ticket.Priority;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The promise of one contract for one priority, in working minutes. */
@Entity
public class SlaPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Contract contract;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Priority priority;

    private int responseMinutes;

    private int resolutionMinutes;

    protected SlaPolicy() {
    }

    public SlaPolicy(Contract contract, Priority priority, int responseMinutes, int resolutionMinutes) {
        this.contract = contract;
        this.priority = priority;
        change(responseMinutes, resolutionMinutes);
    }

    public final void change(int responseMinutes, int resolutionMinutes) {
        this.responseMinutes = responseMinutes;
        this.resolutionMinutes = resolutionMinutes;
    }

    public Long getId() {
        return id;
    }

    public Contract getContract() {
        return contract;
    }

    public Priority getPriority() {
        return priority;
    }

    public int getResponseMinutes() {
        return responseMinutes;
    }

    public int getResolutionMinutes() {
        return resolutionMinutes;
    }
}
