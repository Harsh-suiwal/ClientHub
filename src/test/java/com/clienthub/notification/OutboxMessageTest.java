package com.clienthub.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OutboxMessageTest {

    @Test
    void waitsLongerAfterEachFailureAndStopsAfterFive() {
        Instant now = Instant.parse("2026-03-02T04:30:00Z");
        OutboxMessage message = new OutboxMessage("a@x.test", "Hello", "Text", now);
        List<Long> waits = new ArrayList<>();
        while (message.getStatus() == OutboxStatus.PENDING) {
            message.failed(now);
            waits.add(Duration.between(now, message.getNextAttemptAt()).toMinutes());
        }
        assertThat(message.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(message.getAttempts()).isEqualTo(5);
        assertThat(waits.subList(0, 4)).containsExactly(1L, 2L, 4L, 8L);
    }
}
