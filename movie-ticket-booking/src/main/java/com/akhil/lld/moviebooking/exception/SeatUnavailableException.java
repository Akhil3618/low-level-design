package com.akhil.lld.moviebooking.exception;

public class SeatUnavailableException extends RuntimeException {

    public SeatUnavailableException(String showId, String seatId) {
        super("Seat " + seatId + " is not available for show " + showId);
    }
}
