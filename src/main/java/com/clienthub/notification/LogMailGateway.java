package com.clienthub.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The default: writes each email to the application log. */
public class LogMailGateway implements MailGateway {

    private static final Logger log = LoggerFactory.getLogger(LogMailGateway.class);

    @Override
    public void send(String recipient, String subject, String body) {
        log.info("Email to {}: {} | {}", recipient, subject, body);
    }
}
