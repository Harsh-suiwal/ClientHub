package com.clienthub.common;

/** Turns IN_PROGRESS into "In progress". */
public final class Labels {

    private Labels() {
    }

    public static String of(Enum<?> value) {
        if (value == null) {
            return "";
        }
        if (value.name().equals("WAITING_CLIENT")) {
            return "Waiting for client";
        }
        String text = value.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
