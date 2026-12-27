package com.clienthub.common;

/**
 * The record does not exist, or this user must not know that it exists. Becomes status 404.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
