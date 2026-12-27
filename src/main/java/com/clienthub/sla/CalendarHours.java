package com.clienthub.sla;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** One opening window. 9:00 to 13:00 is stored as 540 to 780. */
@Embeddable
public record CalendarHours(
        @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) DayOfWeek dayOfWeek,
        int opensMinute,
        int closesMinute) {

    public String opens() {
        return format(opensMinute);
    }

    public String closes() {
        return format(closesMinute);
    }

    private static String format(int minute) {
        return "%02d:%02d".formatted(minute / 60, minute % 60);
    }
}
