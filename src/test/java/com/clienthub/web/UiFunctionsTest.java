package com.clienthub.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UiFunctionsTest {

    @Test
    void neverDividesByZero() {
        assertThat(UiFunctions.percent(0, 0)).isZero();
        assertThat(UiFunctions.percent(1, 3)).isEqualTo(33);
    }

    @Test
    void showsTimesInIndia() {
        assertThat(UiFunctions.time(Instant.parse("2026-03-02T20:00:00Z"))).isEqualTo("3 Mar 2026, 01:30");
    }

    @Test
    void writesMinutesAsHours() {
        assertThat(UiFunctions.duration(0)).isEqualTo("0m");
        assertThat(UiFunctions.duration(60)).isEqualTo("1h");
        assertThat(UiFunctions.duration(95)).isEqualTo("1h 35m");
    }
}
