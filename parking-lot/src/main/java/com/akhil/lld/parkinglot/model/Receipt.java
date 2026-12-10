package com.akhil.lld.parkinglot.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * Returned at the exit gate with the amount the driver has to pay.
 */
public record Receipt(Ticket ticket, Instant exitTime, Duration parkedFor, BigDecimal fee) {
}
