package com.akhil.lld.moviebooking.exception;

import com.akhil.lld.moviebooking.model.BookingStatus;

public class InvalidBookingStateException extends RuntimeException {

    public InvalidBookingStateException(String bookingId, BookingStatus from, BookingStatus to) {
        super("Booking " + bookingId + " cannot move from " + from + " to " + to);
    }
}
