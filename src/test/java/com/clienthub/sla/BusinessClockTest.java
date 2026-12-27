package com.clienthub.sla;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.clienthub.sla.BusinessClock.Window;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 6 March 2026 is a Friday. */
class BusinessClockTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final DayOfWeek[] WEEKDAYS = Arrays.copyOf(DayOfWeek.values(), 5);

    private final BusinessClock office = clock(INDIA, WEEKDAYS, Set.of(), new Window(540, 1080));
    private final BusinessClock withLunch =
            clock(INDIA, WEEKDAYS, Set.of(), new Window(540, 780), new Window(840, 1080));
    private final BusinessClock always = clock(INDIA, DayOfWeek.values(), Set.of(), new Window(0, 1440));

    @ParameterizedTest(name = "{3}: {0} plus {1} hours is {2}")
    @CsvSource({
            "2026-03-06T10:00, 3, 2026-03-06T13:00, within a day",
            "2026-03-06T17:00, 1, 2026-03-06T18:00, exactly at closing time",
            "2026-03-06T17:00, 4, 2026-03-09T12:00, over a weekend",
            "2026-03-05T22:00, 2, 2026-03-06T11:00, started at night",
            "2026-03-05T06:00, 2, 2026-03-05T11:00, started before opening",
            "2026-03-06T18:00, 1, 2026-03-09T10:00, started at closing time",
            "2026-03-07T12:00, 9, 2026-03-09T18:00, started on a Saturday",
            "2026-03-02T09:00, 45, 2026-03-06T18:00, a whole week",
    })
    void addsWorkingTime(LocalDateTime start, int hours, LocalDateTime end, String why) {
        assertThat(office.add(at(start), Duration.ofHours(hours))).isEqualTo(at(end));
        assertThat(office.between(at(start), at(end))).isEqualTo(Duration.ofHours(hours));
    }

    @Test
    void skipsHolidays() {
        BusinessClock clock = clock(INDIA, WEEKDAYS, Set.of(LocalDate.of(2026, 3, 9)), new Window(540, 1080));
        assertThat(clock.add(at("2026-03-06T17:00"), Duration.ofHours(4))).isEqualTo(at("2026-03-10T12:00"));
    }

    @Test
    void skipsTheLunchBreak() {
        assertThat(withLunch.add(at("2026-03-06T12:00"), Duration.ofHours(2))).isEqualTo(at("2026-03-06T15:00"));
        assertThat(withLunch.add(at("2026-03-06T13:30"), Duration.ofMinutes(10))).isEqualTo(at("2026-03-06T14:10"));
        assertThat(withLunch.between(at("2026-03-06T13:00"), at("2026-03-06T14:00"))).isZero();
    }

    @Test
    void countsEveryMinuteWith24HourCover() {
        assertThat(always.add(at("2026-03-06T23:30"), Duration.ofHours(50))).isEqualTo(at("2026-03-09T01:30"));
        assertThat(always.between(at("2026-03-06T00:00"), at("2026-03-08T00:00"))).isEqualTo(Duration.ofDays(2));
    }

    @Test
    void followsTheZoneOfTheCalendarAlsoWhenClocksChange() {
        // New York moves its clocks one hour forward on Sunday 8 March 2026
        ZoneId newYork = ZoneId.of("America/New_York");
        BusinessClock clock = clock(newYork, WEEKDAYS, Set.of(), new Window(540, 1080));
        Instant friday = LocalDateTime.parse("2026-03-06T17:00").atZone(newYork).toInstant();
        assertThat(clock.add(friday, Duration.ofHours(4)))
                .isEqualTo(LocalDateTime.parse("2026-03-09T12:00").atZone(newYork).toInstant());
    }

    @Test
    void addAndBetweenAgreeForRandomInputs() {
        Random random = new Random(42);
        BusinessClock[] clocks = {office, withLunch, always,
                clock(INDIA, WEEKDAYS, Set.of(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 4, 3)),
                        new Window(540, 780), new Window(840, 1080))};
        Instant base = at("2026-01-01T00:00");
        for (int i = 0; i < 4000; i++) {
            BusinessClock clock = clocks[i % clocks.length];
            Instant start = base.plusSeconds(random.nextInt(200 * 24 * 3600));
            Duration work = Duration.ofSeconds(random.nextInt(100 * 3600));
            assertThat(clock.between(start, clock.add(start, work))).as("%s plus %s", start, work).isEqualTo(work);
        }
    }

    @Test
    void betweenIsZeroWhenTheEndIsNotAfterTheStart() {
        assertThat(office.between(at("2026-03-06T12:00"), at("2026-03-06T12:00"))).isZero();
        assertThat(office.between(at("2026-03-06T12:00"), at("2026-03-06T10:00"))).isZero();
    }

    @Test
    void stopsWithAnErrorInsteadOfLoopingForever() {
        BusinessClock closed = new BusinessClock(INDIA, Map.of(), Set.of());
        assertThatIllegalStateException().isThrownBy(() -> closed.add(at("2026-03-06T12:00"), Duration.ofHours(1)));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> office.add(at("2026-03-06T12:00"), Duration.ofHours(-1)));
    }

    private static BusinessClock clock(ZoneId zone, DayOfWeek[] days, Set<LocalDate> holidays, Window... windows) {
        Map<DayOfWeek, List<Window>> hours = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : days) {
            hours.put(day, List.of(windows));
        }
        return new BusinessClock(zone, hours, holidays);
    }

    private static Instant at(String local) {
        return at(LocalDateTime.parse(local));
    }

    private static Instant at(LocalDateTime local) {
        return local.atZone(INDIA).toInstant();
    }
}
