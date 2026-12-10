package com.akhil.lld.moviebooking.exception;

public class HoldExpiredException extends RuntimeException {

    public HoldExpiredException(String bookingId) {
        super("The seat hold for booking " + bookingId + " has expired");
    }
}
