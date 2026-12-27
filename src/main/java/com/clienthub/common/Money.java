package com.clienthub.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money rules in one place. Money is always BigDecimal with two decimals. */
public final class Money {

    private static final BigDecimal MINUTES_PER_HOUR = new BigDecimal("60");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private Money() {
    }

    /** 20 minutes at 1000.00 an hour is 333.33. */
    public static BigDecimal forMinutes(BigDecimal hourlyRate, int minutes) {
        return hourlyRate.multiply(BigDecimal.valueOf(minutes)).divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal tax(BigDecimal subtotal, BigDecimal ratePercent) {
        return subtotal.multiply(ratePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    /** Indian grouping: 1234567.5 becomes 12,34,567.50. */
    public static String format(BigDecimal value) {
        String plain = (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP).toPlainString();
        int dot = plain.indexOf('.');
        // A comma goes before the last three digits, then before every two digits
        String whole = plain.substring(0, dot)
                .replaceAll("(?<=\\d)(?=(\\d\\d)*\\d{3}$)", ",");
        return whole + plain.substring(dot);
    }
}
