package com.clienthub.contract;

import com.clienthub.ticket.Priority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

public class ContractForm {

    /** Both fields empty means that the contract does not cover this priority. */
    public static class PolicyForm {

        @Min(value = 1, message = "Enter at least 1 minute")
        private Integer responseMinutes;

        @Min(value = 1, message = "Enter at least 1 minute")
        private Integer resolutionMinutes;

        public Integer getResponseMinutes() {
            return responseMinutes;
        }

        public void setResponseMinutes(Integer responseMinutes) {
            this.responseMinutes = responseMinutes;
        }

        public Integer getResolutionMinutes() {
            return resolutionMinutes;
        }

        public void setResolutionMinutes(Integer resolutionMinutes) {
            this.resolutionMinutes = resolutionMinutes;
        }
    }

    private Long id;

    @NotNull(message = "Choose a client")
    private Long clientId;

    @NotNull(message = "Choose a working calendar")
    private Long calendarId;

    @NotBlank(message = "Enter a name")
    @Size(max = 120)
    private String name;

    @NotNull(message = "Enter the start date")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startsOn;

    @NotNull(message = "Enter the end date")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endsOn;

    @NotNull(message = "Enter the hourly rate")
    @DecimalMin(value = "0.01", message = "The rate must be above zero")
    @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimals")
    private BigDecimal hourlyRate;

    @Valid
    private Map<Priority, PolicyForm> policies = new EnumMap<>(Priority.class);

    public ContractForm() {
        for (Priority priority : Priority.values()) {
            policies.put(priority, new PolicyForm());
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getCalendarId() {
        return calendarId;
    }

    public void setCalendarId(Long calendarId) {
        this.calendarId = calendarId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public void setStartsOn(LocalDate startsOn) {
        this.startsOn = startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public void setEndsOn(LocalDate endsOn) {
        this.endsOn = endsOn;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public Map<Priority, PolicyForm> getPolicies() {
        return policies;
    }

    public void setPolicies(Map<Priority, PolicyForm> policies) {
        this.policies = policies;
    }
}
