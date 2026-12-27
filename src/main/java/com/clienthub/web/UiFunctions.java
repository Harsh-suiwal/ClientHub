package com.clienthub.web;

import com.clienthub.common.AppTime;
import com.clienthub.common.Labels;
import com.clienthub.common.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatting for JSP pages. Declared as ui:... functions in WEB-INF/ui.tld. */
public final class UiFunctions {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(AppTime.ZONE);
    private static final DateTimeFormatter SHORT_TIME =
            DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH).withZone(AppTime.ZONE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private UiFunctions() {
    }

    public static String time(Instant value) {
        return value == null ? "" : TIME.format(value);
    }

    public static String shortTime(Instant value) {
        return value == null ? "" : SHORT_TIME.format(value);
    }

    public static String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }

    public static String day(LocalDate value, String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH).format(value);
    }

    /** 95 becomes "1h 35m". */
    public static String duration(long minutes) {
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours == 0) {
            return rest + "m";
        }
        return rest == 0 ? hours + "h" : hours + "h " + rest + "m";
    }

    public static String money(BigDecimal value) {
        return "₹" + Money.format(value);
    }

    public static String label(Enum<?> value) {
        return Labels.of(value);
    }

    /** "Asha Rao" becomes "AR". */
    public static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        return (parts.length == 1 ? first : first + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    /** Share of the total as 0 to 100. Safe when the total is zero. */
    public static int percent(long part, long total) {
        return total <= 0 ? 0 : (int) Math.clamp(Math.round(part * 100.0 / total), 0, 100);
    }
}
