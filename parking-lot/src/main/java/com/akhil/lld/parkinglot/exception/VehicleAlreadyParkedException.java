package com.akhil.lld.parkinglot.exception;

public class VehicleAlreadyParkedException extends RuntimeException {

    public VehicleAlreadyParkedException(String licensePlate) {
        super("Vehicle " + licensePlate + " is already parked");
    }
}
