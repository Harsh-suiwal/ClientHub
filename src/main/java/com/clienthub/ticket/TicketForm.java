package com.clienthub.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TicketForm {

    @NotBlank(message = "Describe the problem in one line")
    @Size(max = 160, message = "Use at most 160 characters")
    private String title;

    @NotBlank(message = "Tell us what happened")
    @Size(max = 4000, message = "Use at most 4000 characters")
    private String description;

    @NotNull(message = "Choose a category")
    private Long categoryId;

    @NotNull(message = "Choose a priority")
    private Priority priority;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }
}
