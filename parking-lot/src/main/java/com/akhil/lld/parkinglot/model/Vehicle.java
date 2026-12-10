package com.akhil.lld.parkinglot.model;

import java.util.Locale;
import java.util.Objects;

/**
 * A vehicle identified by its licence plate. Plates are normalised to upper case
 * so "dl01ab1234" and "DL01AB1234" are treated as the same vehicle.
 */
public record Vehicle(String licensePlate, VehicleType type) {

    public Vehicle {
        Objects.requireNonNull(type, "type must not be null");
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("licensePlate must not be blank");
        }
        licensePlate = licensePlate.trim().toUpperCase(Locale.ROOT);
    }
}
