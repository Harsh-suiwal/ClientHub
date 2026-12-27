package com.clienthub.invoice;

import java.util.Set;

public enum InvoiceStatus {
    DRAFT, ISSUED, PAID, VOID;

    public Set<InvoiceStatus> next() {
        return switch (this) {
            case DRAFT -> Set.of(ISSUED, VOID);
            case ISSUED -> Set.of(PAID, VOID);
            case PAID, VOID -> Set.of();
        };
    }

    public boolean isVisibleToClient() {
        return this == ISSUED || this == PAID;
    }
}
