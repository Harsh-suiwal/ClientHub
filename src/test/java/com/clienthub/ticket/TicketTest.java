package com.clienthub.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.clienthub.client.Client;
import com.clienthub.common.RuleException;
import com.clienthub.contract.Contract;
import com.clienthub.sla.BusinessCalendar;
import com.clienthub.sla.CalendarHours;
import com.clienthub.user.Role;
import com.clienthub.user.User;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Open from 9:00 to 18:00 on weekdays. High priority: reply in 2 hours, fix in 8 hours. 2 March 2026 is a Monday. */
class TicketTest {

    private static final Instant CREATED = at("2026-03-02T10:00");

    private final User engineer = new User("e@x.test", "", "Asha Rao", Role.ENGINEER, null);

    @Test
    void calculatesBothDeadlinesWhenItIsCreated() {
        Ticket ticket = ticket();
        assertThat(ticket.getResponseDueAt()).isEqualTo(at("2026-03-02T12:00"));
        assertThat(ticket.getResolutionDueAt()).isEqualTo(at("2026-03-02T18:00"));
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void pausesTheDeadlineWhileWaitingForTheClient() {
        Ticket ticket = started();
        ticket.moveTo(TicketStatus.WAITING_CLIENT, at("2026-03-02T15:00")); // 3 hours left
        ticket.moveTo(TicketStatus.IN_PROGRESS, at("2026-03-04T17:00"));
        assertThat(ticket.getResolutionDueAt()).isEqualTo(at("2026-03-05T11:00"));
        assertThat(ticket.getPausedAt()).isNull();
    }

    @Test
    void continuesTheDeadlineWhenAResolvedTicketIsReopened() {
        Ticket ticket = started();
        ticket.moveTo(TicketStatus.RESOLVED, at("2026-03-02T16:00")); // 2 hours left
        assertThat(ticket.getResolvedAt()).isEqualTo(at("2026-03-02T16:00"));
        ticket.moveTo(TicketStatus.IN_PROGRESS, at("2026-03-06T17:00"));
        assertThat(ticket.getResolutionDueAt()).isEqualTo(at("2026-03-09T10:00"));
        assertThat(ticket.getResolvedAt()).isNull();
    }

    @Test
    void keepsADeadlineThatWasAlreadyMissed() {
        Ticket ticket = started();
        ticket.moveTo(TicketStatus.WAITING_CLIENT, at("2026-03-03T10:00"));
        ticket.moveTo(TicketStatus.IN_PROGRESS, at("2026-03-04T10:00"));
        assertThat(ticket.getResolutionDueAt()).isEqualTo(at("2026-03-02T18:00"));
    }

    @Test
    void onlyTheFirstStaffReplyCounts() {
        Ticket ticket = started();
        ticket.recordStaffReply(at("2026-03-02T11:00"));
        ticket.recordStaffReply(at("2026-03-02T12:00"));
        assertThat(ticket.getFirstRespondedAt()).isEqualTo(at("2026-03-02T11:00"));
    }

    @Test
    void canBeStartedOnlyOnce() {
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> started().start(engineer))
                .withMessageContaining("Asha Rao");
    }

    @ParameterizedTest(name = "{0} to {1}")
    @MethodSource("forbiddenMoves")
    void refusesEveryOtherStatusChange(TicketStatus from, TicketStatus to) {
        Ticket ticket = in(from);
        assertThatExceptionOfType(RuleException.class).isThrownBy(() -> ticket.moveTo(to, at("2026-03-02T16:00")));
        assertThat(ticket.getStatus()).isEqualTo(from);
    }

    /** All pairs that are not in the workflow table. OPEN to IN_PROGRESS needs start(), so moveTo refuses it too. */
    static Stream<Arguments> forbiddenMoves() {
        List<String> allowed = List.of("IN_PROGRESS>WAITING_CLIENT", "IN_PROGRESS>RESOLVED",
                "WAITING_CLIENT>IN_PROGRESS", "RESOLVED>IN_PROGRESS", "RESOLVED>CLOSED");
        return Arrays.stream(TicketStatus.values()).flatMap(from -> Arrays.stream(TicketStatus.values())
                .filter(to -> !allowed.contains(from + ">" + to)).map(to -> Arguments.of(from, to)));
    }

    private Ticket in(TicketStatus status) {
        if (status == TicketStatus.OPEN) {
            return ticket();
        }
        Ticket ticket = started();
        Instant now = at("2026-03-02T14:00");
        switch (status) {
            case WAITING_CLIENT, RESOLVED -> ticket.moveTo(status, now);
            case CLOSED -> {
                ticket.moveTo(TicketStatus.RESOLVED, now);
                ticket.moveTo(TicketStatus.CLOSED, now);
            }
            default -> { }
        }
        return ticket;
    }

    private Ticket started() {
        Ticket ticket = ticket();
        ticket.start(engineer);
        return ticket;
    }

    private static Ticket ticket() {
        Client client = new Client("C1", "Client", "c@x.test");
        BusinessCalendar calendar = new BusinessCalendar("Office", "Asia/Kolkata", Arrays.stream(DayOfWeek.values())
                .limit(5).map(day -> new CalendarHours(day, 540, 1080)).toList(), List.of());
        Contract contract = new Contract(client, calendar, "Care", LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31), new BigDecimal("1000.00"));
        contract.setPolicy(Priority.HIGH, 120, 480);
        User requester = new User("p@x.test", "", "Priya", Role.CLIENT, client);
        return new Ticket(requester, contract, contract.policy(Priority.HIGH).orElseThrow(),
                new TicketCategory("Web", null), "Broken", "It is broken", CREATED);
    }

    private static Instant at(String local) {
        return LocalDateTime.parse(local).atZone(ZoneId.of("Asia/Kolkata")).toInstant();
    }
}
