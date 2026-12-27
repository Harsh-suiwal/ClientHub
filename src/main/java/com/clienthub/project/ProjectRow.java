package com.clienthub.project;

import java.time.LocalDate;

public record ProjectRow(Long id, String name, String clientName, String managerName, ProjectStatus status,
                         LocalDate startsOn, LocalDate endsOn, long members, long milestones, long milestonesDone) {
}
