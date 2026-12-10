package com.akhil.lld.parkinglot.exception;

import com.akhil.lld.parkinglot.model.VehicleType;

public class ParkingFullException extends RuntimeException {

    public ParkingFullException(VehicleType vehicleType) {
        super("No free spot for vehicle type " + vehicleType);
    }
}
