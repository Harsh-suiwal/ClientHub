package com.clienthub.contract;

import com.clienthub.client.Client;
import com.clienthub.sla.BusinessCalendar;
import com.clienthub.sla.SlaPolicy;
import com.clienthub.ticket.Priority;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** What a client bought: a price per hour, working hours and promises per priority. */
@Entity
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    private BusinessCalendar calendar;

    private String name;

    private LocalDate startsOn;

    private LocalDate endsOn;

    private BigDecimal hourlyRate;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SlaPolicy> policies = new ArrayList<>();

    protected Contract() {
    }

    public Contract(Client client, BusinessCalendar calendar, String name, LocalDate startsOn, LocalDate endsOn,
                    BigDecimal hourlyRate) {
        this.client = client;
        change(calendar, name, startsOn, endsOn, hourlyRate);
    }

    public final void change(BusinessCalendar calendar, String name, LocalDate startsOn, LocalDate endsOn,
                             BigDecimal hourlyRate) {
        this.calendar = calendar;
        this.name = name;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.hourlyRate = hourlyRate;
    }

    public Optional<SlaPolicy> policy(Priority priority) {
        return policies.stream().filter(p -> p.getPriority() == priority).findFirst();
    }

    public void setPolicy(Priority priority, int responseMinutes, int resolutionMinutes) {
        policy(priority).ifPresentOrElse(
                p -> p.change(responseMinutes, resolutionMinutes),
                () -> policies.add(new SlaPolicy(this, priority, responseMinutes, resolutionMinutes)));
    }

    public void removePolicy(Priority priority) {
        policies.removeIf(p -> p.getPriority() == priority);
    }

    public Long getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public BusinessCalendar getCalendar() {
        return calendar;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public List<SlaPolicy> getPolicies() {
        return policies;
    }
}
