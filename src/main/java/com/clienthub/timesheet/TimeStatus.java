package com.clienthub.timesheet;

public enum TimeStatus {
    DRAFT, SUBMITTED, APPROVED, REJECTED;

    /** Submitted and approved time can't change any more. */
    public boolean isEditable() {
        return this == DRAFT || this == REJECTED;
    }
}
