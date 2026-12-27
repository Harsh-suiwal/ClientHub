package com.clienthub.dashboard;

import com.clienthub.assignment.EngineerCandidate;
import com.clienthub.ticket.Priority;
import com.clienthub.ticket.TicketCounts;
import com.clienthub.ticket.TicketRow;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Percentages and averages are null when there is no data, so the page can say "No data". */
public record DashboardView(TicketCounts counts, List<AgeRow> ages, OnTime thisMonth, OnTime lastMonth,
                            Long firstResponseMinutes, List<EngineerCandidate> workload, int maxWorkload,
                            long billableMinutes, long totalMinutes, List<Unpaid> unpaid, BigDecimal unpaidTotal,
                            List<DayCount> created, long createdMax, List<TicketRow> urgent) {

    /** Unfinished tickets of one priority by age: under 1 day, 1 to 3, 3 to 7, and over 7 days. */
    public record AgeRow(Priority priority, long day, long threeDays, long week, long older) {

        public long getTotal() {
            return day + threeDays + week + older;
        }

        public List<Long> getCells() {
            return List.of(day, threeDays, week, older);
        }
    }

    public record OnTime(long onTime, long resolved) {

        public Integer getPercent() {
            return resolved == 0 ? null : (int) Math.round(onTime * 100.0 / resolved);
        }
    }

    public record Unpaid(String clientName, BigDecimal total, long invoices) {
    }

    public record DayCount(LocalDate day, long count) {
    }
}
