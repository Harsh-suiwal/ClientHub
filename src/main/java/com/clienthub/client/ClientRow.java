package com.clienthub.client;

public record ClientRow(Long id, String code, String name, String billingEmail, boolean active,
                        long users, long contracts) {
}
