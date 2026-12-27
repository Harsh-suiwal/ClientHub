package com.clienthub.project;

import com.clienthub.timesheet.TimeRow;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProjectView(Long id, String name, String clientName, String contractName, BigDecimal hourlyRate,
                          String managerName, ProjectStatus status, LocalDate startsOn, LocalDate endsOn,
                          List<Member> members, List<MilestoneRow> milestones, List<TimeRow> recentTime,
                          long totalMinutes, long approvedMinutes) {

    public record Member(Long id, String name, long minutes) {
    }

    public record MilestoneRow(Long id, String name, LocalDate dueOn, LocalDate completedOn, boolean late) {
    }
}
