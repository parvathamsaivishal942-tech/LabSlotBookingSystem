package com.labslot.domain;

import java.util.Set;

/**
 * The life of a booking. Allowed moves are listed in .planning/04-domain-model.md.
 */
public enum BookingStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED;

    /** Statuses that hold a seat. A student may have at most one of these per slot (rule R3). */
    public static final Set<BookingStatus> ACTIVE = Set.of(PENDING, APPROVED);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** REJECTED and CANCELLED are final: nothing can happen to them any more. */
    public boolean isFinal() {
        return !isActive();
    }
}
