package com.akhil.lld.moviebooking.model;

/**
 * Lifecycle of a booking. The allowed moves are kept here so no caller can, for
 * example, cancel a booking whose payment already failed.
 *
 * <pre>
 * PENDING --> CONFIRMED --> CANCELLED
 *    |
 *    +--> FAILED | EXPIRED | CANCELLED
 * </pre>
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    FAILED,
    EXPIRED,
    CANCELLED;

    public boolean canMoveTo(BookingStatus next) {
        return switch (this) {
            case PENDING -> next != PENDING;
            case CONFIRMED -> next == CANCELLED;
            case FAILED, EXPIRED, CANCELLED -> false;
        };
    }
}
