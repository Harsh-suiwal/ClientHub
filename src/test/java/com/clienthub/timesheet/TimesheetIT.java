package com.clienthub.timesheet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.clienthub.common.NotFoundException;
import com.clienthub.common.RuleException;
import com.clienthub.support.DatabaseTest;
import com.clienthub.support.Fixtures.Company;
import com.clienthub.user.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class TimesheetIT extends DatabaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @Autowired
    private TimesheetService timesheets;

    @Test
    void theDailyLimitHoldsWhenRequestsArriveTogether() throws Exception {
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticketOf(fixtures.company(), engineer);

        List<Throwable> errors = together(6, i -> timesheets.save(fixtures.time(ticket, TODAY, 500), engineer));

        assertThat(errors).hasSize(4).allMatch(e -> e instanceof RuleException);
        assertThat(jdbc.queryForObject("select sum(minutes) from time_entry where user_id = ?", Integer.class,
                engineer.getId())).isEqualTo(1000);
    }

    @Test
    void exactlyOneFullDayIsAllowed() {
        CurrentUser engineer = fixtures.engineer();
        Long ticket = fixtures.ticketOf(fixtures.company(), engineer);
        timesheets.save(fixtures.time(ticket, TODAY, 1440), engineer);
        assertRefused(() -> timesheets.save(fixtures.time(ticket, TODAY, 1), engineer));
        timesheets.save(fixtures.time(ticket, TODAY.minusDays(1), 1), engineer);
    }

    @Test
    void timeIsOnlyForOwnTicketsAndNotForTheFuture() {
        Company company = fixtures.company();
        CurrentUser engineer = fixtures.engineer();
        CurrentUser colleague = fixtures.engineer();
        Long ticket = fixtures.ticketOf(company, engineer);
        assertRefused(() -> timesheets.save(fixtures.time(ticket, TODAY, 60), colleague));
        assertRefused(() -> timesheets.save(fixtures.time(ticket, TODAY.plusDays(1), 60), engineer));

        timesheets.save(fixtures.time(ticket, TODAY, 60), engineer);
        Long entry = jdbc.queryForObject("select id from time_entry where user_id = ?", Long.class, engineer.getId());
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> timesheets.form(entry, colleague));
        assertThatExceptionOfType(NotFoundException.class).isThrownBy(() -> timesheets.delete(entry, colleague));
    }

    private static void assertRefused(Runnable action) {
        assertThatExceptionOfType(RuleException.class).isThrownBy(action::run);
    }
}
