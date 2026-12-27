package com.clienthub.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({"1000.00, 20, 333.33", "1000.00, 40, 666.67", "1500.00, 60, 1500.00", "0.30, 1, 0.01",
            "999.99, 1, 16.67"})
    void roundsHalfUpToTwoDecimals(BigDecimal rate, int minutes, BigDecimal amount) {
        assertThat(Money.forMinutes(rate, minutes)).isEqualTo(amount);
    }

    @Test
    void calculatesTax() {
        assertThat(Money.tax(new BigDecimal("333.33"), new BigDecimal("18"))).isEqualTo("60.00");
        assertThat(Money.tax(new BigDecimal("333.33"), BigDecimal.ZERO)).isEqualTo("0.00");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"0 | 0.00", "999.5 | 999.50", "1000 | 1,000.00", "123456.78 | 1,23,456.78",
            "1234567.5 | 12,34,567.50", "123456789 | 12,34,56,789.00"})
    void groupsDigitsTheIndianWay(BigDecimal value, String text) {
        assertThat(Money.format(value)).isEqualTo(text);
    }
}
