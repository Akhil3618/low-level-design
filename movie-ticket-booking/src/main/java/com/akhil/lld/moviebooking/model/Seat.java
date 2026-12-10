package com.akhil.lld.moviebooking.model;

/**
 * A physical seat in a screen, for example "C7". The same seat appears in every show on that screen.
 */
public record Seat(String id, SeatCategory category) {
}
