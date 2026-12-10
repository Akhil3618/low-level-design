package com.akhil.lld.parkinglot.model;

import java.time.Instant;

/**
 * Issued at the entry gate. The ticket id is what the driver hands back at the exit.
 */
public record Ticket(String id, Vehicle vehicle, ParkingSpot spot, Instant entryTime) {
}
