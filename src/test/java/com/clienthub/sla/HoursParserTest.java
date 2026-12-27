package com.clienthub.sla;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HoursParserTest {

    @Test
    void readsSeveralWindows() {
        assertThat(HoursParser.hours(DayOfWeek.MONDAY, "09:00-13:00, 14:00 - 24:00")).containsExactly(
                new CalendarHours(DayOfWeek.MONDAY, 540, 780), new CalendarHours(DayOfWeek.MONDAY, 840, 1440));
        assertThat(HoursParser.hours(DayOfWeek.SUNDAY, " ")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"9-5", "13:00-09:00", "09:00-13:00, 12:00-18:00", "09:75-10:00", "20:00-25:00",
            "09:00-09:00"})
    void refusesWrongHours(String text) {
        assertThatIllegalArgumentException().isThrownBy(() -> HoursParser.hours(DayOfWeek.MONDAY, text));
    }

    @Test
    void readsHolidays() {
        assertThat(HoursParser.holidays("2026-01-26\n\n2026-08-15"))
                .containsExactly(LocalDate.of(2026, 1, 26), LocalDate.of(2026, 8, 15));
        assertThatIllegalArgumentException().isThrownBy(() -> HoursParser.holidays("26 January"));
    }
}
