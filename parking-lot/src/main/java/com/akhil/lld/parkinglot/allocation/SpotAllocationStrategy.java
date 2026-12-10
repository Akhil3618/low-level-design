package com.akhil.lld.parkinglot.allocation;

import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.ParkingSpot;
import com.akhil.lld.parkinglot.model.Vehicle;

import java.util.List;

/**
 * Strategy for choosing where a vehicle should park.
 * <p>
 * It returns an ordered list of candidates instead of a single spot. Under load
 * another thread may grab the first candidate, so the caller simply tries the next one.
 */
public interface SpotAllocationStrategy {

    List<ParkingSpot> candidates(List<ParkingFloor> floors, Vehicle vehicle);
}
