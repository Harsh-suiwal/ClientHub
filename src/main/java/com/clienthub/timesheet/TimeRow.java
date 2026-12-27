package com.clienthub.timesheet;

import java.time.LocalDate;

/** One time entry in a list. Exactly one of ticketId and projectId is set. */
public record TimeRow(Long id, String userName, Long ticketId, Long projectId, String targetName, String clientName,
                      LocalDate workDate, int minutes, boolean billable, String note, TimeStatus status,
                      String rejectedReason) {
}
