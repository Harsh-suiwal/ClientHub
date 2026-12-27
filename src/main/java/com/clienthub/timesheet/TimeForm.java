package com.clienthub.timesheet;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class TimeForm {

    private Long id;

    /** T12 is ticket 12, and P3 is project 3. */
    @NotBlank(message = "Choose a ticket or project")
    @Pattern(regexp = "([TP]\\d{1,15})?", message = "Choose a ticket or project")
    private String target;

    @NotNull(message = "Enter the date")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate workDate;

    @NotNull(message = "Enter the minutes")
    @Min(value = 1, message = "Enter at least 1 minute")
    @Max(value = 1440, message = "A day has only 1440 minutes")
    private Integer minutes;

    private boolean billable = true;

    @NotBlank(message = "Say what you did")
    @Size(max = 500, message = "Use at most 500 characters")
    private String note;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }

    public Integer getMinutes() {
        return minutes;
    }

    public void setMinutes(Integer minutes) {
        this.minutes = minutes;
    }

    public boolean isBillable() {
        return billable;
    }

    public void setBillable(boolean billable) {
        this.billable = billable;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
