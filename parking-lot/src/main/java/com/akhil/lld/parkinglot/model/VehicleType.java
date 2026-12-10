package com.akhil.lld.parkinglot.model;

/**
 * Vehicle categories the lot accepts, each mapped to the smallest spot it needs.
 */
public enum VehicleType {
    MOTORCYCLE(SpotSize.SMALL),
    CAR(SpotSize.MEDIUM),
    TRUCK(SpotSize.LARGE);

    private final SpotSize requiredSpotSize;

    VehicleType(SpotSize requiredSpotSize) {
        this.requiredSpotSize = requiredSpotSize;
    }

    public SpotSize requiredSpotSize() {
        return requiredSpotSize;
    }
}
