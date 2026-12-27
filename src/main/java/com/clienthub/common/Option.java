package com.clienthub.common;

import java.util.Arrays;
import java.util.List;

/** One choice in a select box. */
public record Option(String value, String label) {

    public static Option of(Object value, String label) {
        return new Option(String.valueOf(value), label);
    }

    public static List<Option> of(Enum<?>[] values) {
        return Arrays.stream(values).map(v -> new Option(v.name(), Labels.of(v))).toList();
    }
}
