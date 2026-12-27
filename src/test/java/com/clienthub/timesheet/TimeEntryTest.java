package com.clienthub.timesheet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.clienthub.common.RuleException;
import com.clienthub.ticket.Ticket;
import com.clienthub.user.User;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TimeEntryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 2);
    private static final Instant NOW = Instant.parse("2026-03-02T04:30:00Z");

    private final User engineer = user(1L);
    private final User manager = user(2L);
    private final Ticket ticket = mock(Ticket.class);
    private final TimeEntry entry = new TimeEntry(engineer, ticket, null, DAY, 60, true, "Work");

    @Test
    void rejectedTimeCanBeEditedAndSubmittedAgain() {
        entry.submit();
        entry.reject(manager, "Which page?", NOW);
        assertThat(entry.getRejectedReason()).isEqualTo("Which page?");
        entry.change(ticket, null, DAY, 90, true, "Checkout page");
        entry.submit();
        entry.approve(manager, NOW);
        assertThat(entry.getStatus()).isEqualTo(TimeStatus.APPROVED);
        assertThat(entry.getRejectedReason()).isNull();
    }

    @Test
    void submittedAndApprovedTimeCantBeEdited() {
        entry.submit();
        assertRefused(() -> entry.change(ticket, null, DAY, 5, true, "x"));
        entry.approve(manager, NOW);
        assertRefused(() -> entry.change(ticket, null, DAY, 5, true, "x"));
        assertRefused(entry::submit);
        assertRefused(() -> entry.reject(manager, "Too late", NOW));
        assertThat(entry.getMinutes()).isEqualTo(60);
    }

    @Test
    void nobodyReviewsTheirOwnTimeOrADraft() {
        assertRefused(() -> entry.approve(manager, NOW));
        entry.submit();
        assertRefused(() -> entry.approve(engineer, NOW));
        assertRefused(() -> entry.reject(engineer, "No", NOW));
    }

    @Test
    void belongsToExactlyOneTicketOrProject() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new TimeEntry(engineer, null, null, DAY, 60, true, "Work"));
    }

    private static void assertRefused(Runnable action) {
        assertThatExceptionOfType(RuleException.class).isThrownBy(action::run);
    }

    private static User user(Long id) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        return user;
    }
}
