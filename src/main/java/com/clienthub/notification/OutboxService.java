package com.clienthub.notification;

import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OutboxService {

    public record Mail(Long id, String recipient, String subject, String body) {
    }

    private static final int BATCH = 20;
    private static final int MAX_BODY = 2000;

    private final OutboxRepository messages;
    private final Clock clock;

    public OutboxService(OutboxRepository messages, Clock clock) {
        this.messages = messages;
        this.clock = clock;
    }

    /** Joins the caller's transaction, so the message exists only if the change itself is saved. */
    public void add(String recipient, String subject, String body) {
        String text = body.length() > MAX_BODY ? body.substring(0, MAX_BODY) : body;
        messages.save(new OutboxMessage(recipient, subject, text, clock.instant()));
    }

    @Transactional(readOnly = true)
    public List<Mail> due() {
        return messages.findDue(clock.instant(), BATCH).stream()
                .map(m -> new Mail(m.getId(), m.getRecipient(), m.getSubject(), m.getBody())).toList();
    }

    public void markSent(Long id) {
        messages.require(id).sent();
    }

    public void markFailed(Long id) {
        messages.require(id).failed(clock.instant());
    }
}
