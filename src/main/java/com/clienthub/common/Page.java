package com.clienthub.common;

import java.util.List;

/** One page of a list. Page numbers start at 1. */
public record Page<T>(List<T> items, int number, long total) {

    public static final int SIZE = 15;

    public int getPages() {
        return (int) Math.max(1, (total + SIZE - 1) / SIZE);
    }

    public long getFrom() {
        return total == 0 ? 0 : (number - 1L) * SIZE + 1;
    }

    public long getTo() {
        return Math.min(total, (long) number * SIZE);
    }
}
