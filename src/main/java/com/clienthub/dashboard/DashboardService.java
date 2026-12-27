package com.clienthub.dashboard;

import com.clienthub.assignment.AssignmentService;
import com.clienthub.common.AppTime;
import com.clienthub.sla.BusinessClock;
import com.clienthub.ticket.Priority;
import com.clienthub.ticket.Ticket;
import com.clienthub.ticket.TicketFilter;
import com.clienthub.ticket.TicketRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int TREND_DAYS = 14;
    private static final int RESPONSE_DAYS = 30;
    private static final int RESPONSE_SAMPLE = 500;
    private static final int URGENT = 5;

    private final DashboardRepository repository;
    private final TicketRepository tickets;
    private final AssignmentService assignment;
    private final Clock clock;

    public DashboardService(DashboardRepository repository, TicketRepository tickets, AssignmentService assignment,
                            Clock clock) {
        this.repository = repository;
        this.tickets = tickets;
        this.assignment = assignment;
        this.clock = clock;
    }

    public DashboardView view() {
        Instant now = clock.instant();
        LocalDate today = AppTime.today(clock);
        LocalDate month = today.withDayOfMonth(1);
        long[] minutes = repository.minutesSince(month);
        List<DashboardView.Unpaid> unpaid = repository.unpaid();
        List<DashboardView.DayCount> created = created(today);
        TicketFilter overdue = new TicketFilter();
        overdue.setOverdue(true);
        return new DashboardView(
                tickets.counts(null, now),
                ages(now),
                repository.onTime(start(month), start(month.plusMonths(1))),
                repository.onTime(start(month.minusMonths(1)), start(month)),
                firstResponse(now),
                assignment.engineers(),
                AssignmentService.MAX_WORKLOAD,
                minutes[0], minutes[1],
                unpaid,
                unpaid.stream().map(DashboardView.Unpaid::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                created,
                created.stream().mapToLong(DashboardView.DayCount::count).max().orElse(0),
                tickets.board(overdue, now, URGENT));
    }

    /** Always four rows, highest priority first, also when a priority has no tickets. */
    private List<DashboardView.AgeRow> ages(Instant now) {
        Map<Priority, DashboardView.AgeRow> found = repository.ages(now.minus(Duration.ofDays(1)),
                now.minus(Duration.ofDays(3)), now.minus(Duration.ofDays(7))).stream()
                .collect(Collectors.toMap(DashboardView.AgeRow::priority, row -> row));
        return Arrays.stream(Priority.values()).sorted(Comparator.reverseOrder())
                .map(p -> found.getOrDefault(p, new DashboardView.AgeRow(p, 0, 0, 0, 0))).toList();
    }

    /** Average working minutes from creation to the first public reply. Null when nothing was answered. */
    private Long firstResponse(Instant now) {
        List<Ticket> answered = repository.answeredSince(now.minus(Duration.ofDays(RESPONSE_DAYS)), RESPONSE_SAMPLE);
        if (answered.isEmpty()) {
            return null;
        }
        Map<Long, BusinessClock> clocks = new HashMap<>();
        long total = 0;
        for (Ticket ticket : answered) {
            BusinessClock hours = clocks.computeIfAbsent(ticket.getContract().getCalendar().getId(),
                    id -> ticket.getContract().getCalendar().clock());
            total += hours.between(ticket.getCreatedAt(), ticket.getFirstRespondedAt()).toMinutes();
        }
        return total / answered.size();
    }

    private List<DashboardView.DayCount> created(LocalDate today) {
        LocalDate first = today.minusDays(TREND_DAYS - 1L);
        Map<LocalDate, Long> perDay = repository.createdSince(start(first)).stream()
                .collect(Collectors.groupingBy(at -> at.atZone(AppTime.ZONE).toLocalDate(), Collectors.counting()));
        return IntStream.range(0, TREND_DAYS).mapToObj(first::plusDays)
                .map(day -> new DashboardView.DayCount(day, perDay.getOrDefault(day, 0L))).toList();
    }

    private static Instant start(LocalDate day) {
        return day.atStartOfDay(AppTime.ZONE).toInstant();
    }
}
