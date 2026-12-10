package com.akhil.lld.parkinglot.exception;

public class InvalidTicketException extends RuntimeException {

    public InvalidTicketException(String ticketId) {
        super("Ticket " + ticketId + " is unknown or already used");
    }
}
