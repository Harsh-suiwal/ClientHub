package com.clienthub.common;

/** A business rule refused the action. The message is safe to show to the user. Becomes status 409. */
public class RuleException extends RuntimeException {

    public RuleException(String message) {
        super(message);
    }
}
