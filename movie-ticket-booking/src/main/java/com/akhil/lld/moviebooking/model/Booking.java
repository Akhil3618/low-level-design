package com.akhil.lld.moviebooking.model;

import com.akhil.lld.moviebooking.exception.InvalidBookingStateException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * A user's booking for one or more seats in a show.
 * Status changes go through {@link #moveTo(BookingStatus)}, which enforces the state machine.
 */
public final class Booking {

    private final String id;
    private final String showId;
    private final String userId;
    private final List<Seat> seats;
    private final BigDecimal amount;
    private BookingStatus status = BookingStatus.PENDING;
    private String paymentReference;

    public Booking(String id, String showId, String userId, List<Seat> seats, BigDecimal amount) {
        this.id = id;
        this.showId = showId;
        this.userId = userId;
        this.seats = List.copyOf(seats);
        this.amount = amount;
    }

    public synchronized void moveTo(BookingStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidBookingStateException(id, status, next);
        }
        status = next;
    }

    public synchronized void confirm(String paymentReference) {
        moveTo(BookingStatus.CONFIRMED);
        this.paymentReference = paymentReference;
    }

    public synchronized BookingStatus status() {
        return status;
    }

    public synchronized Optional<String> paymentReference() {
        return Optional.ofNullable(paymentReference);
    }

    public List<String> seatIds() {
        return seats.stream().map(Seat::id).toList();
    }

    public String id() {
        return id;
    }

    public String showId() {
        return showId;
    }

    public String userId() {
        return userId;
    }

    public List<Seat> seats() {
        return seats;
    }

    public BigDecimal amount() {
        return amount;
    }
}
