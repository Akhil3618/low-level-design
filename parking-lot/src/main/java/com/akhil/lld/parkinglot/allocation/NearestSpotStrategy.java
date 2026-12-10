package com.akhil.lld.parkinglot.allocation;

import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.ParkingSpot;
import com.akhil.lld.parkinglot.model.Vehicle;

import java.util.Comparator;
import java.util.List;

/**
 * Picks the free spot closest to the entrance: lowest floor first, then lowest spot number.
 * A motorcycle may end up in a large spot if that is the nearest one.
 */
public final class NearestSpotStrategy implements SpotAllocationStrategy {

    @Override
    public List<ParkingSpot> candidates(List<ParkingFloor> floors, Vehicle vehicle) {
        return floors.stream()
                .sorted(Comparator.comparingInt(ParkingFloor::number))
                .flatMap(floor -> floor.spots().stream())
                .filter(spot -> spot.isFree() && spot.canFit(vehicle))
                .toList();
    }
}
