package com.akhil.lld.parkinglot.model;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * One parking spot. Occupancy is held in an {@link AtomicReference} so two threads
 * racing for the same spot cannot both win: only one compareAndSet succeeds.
 */
public final class ParkingSpot {

    private final String id;
    private final int floorNumber;
    private final int spotNumber;
    private final SpotSize size;
    private final AtomicReference<Vehicle> parkedVehicle = new AtomicReference<>();

    public ParkingSpot(int floorNumber, int spotNumber, SpotSize size) {
        if (floorNumber < 0) {
            throw new IllegalArgumentException("floorNumber must be zero or more");
        }
        if (spotNumber < 1) {
            throw new IllegalArgumentException("spotNumber must start at 1");
        }
        this.floorNumber = floorNumber;
        this.spotNumber = spotNumber;
        this.size = Objects.requireNonNull(size, "size must not be null");
        this.id = "F" + floorNumber + "-" + spotNumber;
    }

    public boolean isFree() {
        return parkedVehicle.get() == null;
    }

    public boolean canFit(Vehicle vehicle) {
        return size.canFit(vehicle.type().requiredSpotSize());
    }

    /**
     * Claims the spot for the vehicle.
     *
     * @return true if the spot was free and fits the vehicle, false otherwise
     */
    public boolean tryOccupy(Vehicle vehicle) {
        Objects.requireNonNull(vehicle, "vehicle must not be null");
        return canFit(vehicle) && parkedVehicle.compareAndSet(null, vehicle);
    }

    public void release() {
        parkedVehicle.set(null);
    }

    public Optional<Vehicle> parkedVehicle() {
        return Optional.ofNullable(parkedVehicle.get());
    }

    public String id() {
        return id;
    }

    public int floorNumber() {
        return floorNumber;
    }

    public int spotNumber() {
        return spotNumber;
    }

    public SpotSize size() {
        return size;
    }

    @Override
    public String toString() {
        return id + "(" + size + ")";
    }
}
