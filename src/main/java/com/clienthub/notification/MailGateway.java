package com.clienthub.notification;

public interface MailGateway {

    /** Throws a RuntimeException when the message could not be sent. */
    void send(String recipient, String subject, String body);
}
