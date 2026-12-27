package com.clienthub.notification;

import com.clienthub.notification.OutboxService.Mail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The two background jobs. One bad ticket or message never stops the others. */
@Component
public class NotificationJobs {

    private static final Logger log = LoggerFactory.getLogger(NotificationJobs.class);

    private final EscalationService escalations;
    private final OutboxService outbox;
    private final MailGateway mail;

    public NotificationJobs(EscalationService escalations, OutboxService outbox, MailGateway mail) {
        this.escalations = escalations;
        this.outbox = outbox;
        this.mail = mail;
    }

    @Scheduled(initialDelay = 20_000, fixedDelay = 60_000)
    public void checkDeadlines() {
        for (Long ticketId : escalations.findTicketsToCheck()) {
            try {
                escalations.check(ticketId);
            } catch (RuntimeException e) {
                log.warn("Could not check the deadlines of ticket {}", ticketId, e);
            }
        }
    }

    /** No transaction is open while the mail server answers. Only the short updates before and after use one. */
    @Scheduled(initialDelay = 30_000, fixedDelay = 30_000)
    public void sendMail() {
        for (Mail message : outbox.due()) {
            try {
                mail.send(message.recipient(), message.subject(), message.body());
            } catch (RuntimeException e) {
                log.warn("Message {} was not sent: {}", message.id(), e.getMessage());
                outbox.markFailed(message.id());
                continue;
            }
            outbox.markSent(message.id());
        }
    }
}
