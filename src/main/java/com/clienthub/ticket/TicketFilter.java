package com.clienthub.ticket;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** The filters of the ticket list, taken from the address. */
public class TicketFilter {

    /** As assignee filter, this means "not assigned". */
    public static final long NOBODY = 0;

    private String q;
    private TicketStatus status;
    private Priority priority;
    private Long clientId;
    private Long assigneeId;
    private boolean overdue;

    /** The active filters as a query string, so that paging keeps them. */
    public String getQuery() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("q", q == null || q.isBlank() ? null : q);
        values.put("status", status);
        values.put("priority", priority);
        values.put("clientId", clientId);
        values.put("assigneeId", assigneeId);
        values.put("overdue", overdue ? true : null);
        return values.entrySet().stream().filter(e -> e.getValue() != null)
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue().toString(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public boolean isOverdue() {
        return overdue;
    }

    public void setOverdue(boolean overdue) {
        this.overdue = overdue;
    }
}
