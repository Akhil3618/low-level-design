package com.akhil.lld.parkinglot.allocation;

import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.ParkingSpot;
import com.akhil.lld.parkinglot.model.Vehicle;

import java.util.Comparator;
import java.util.List;

/**
 * Picks the smallest spot that fits, even if it is on a higher floor.
 * This keeps large spots free for trucks.
 */
public final class BestFitSpotStrategy implements SpotAllocationStrategy {

    private static final Comparator<ParkingSpot> SMALLEST_THEN_NEAREST =
            Comparator.comparing(ParkingSpot::size)
                    .thenComparingInt(ParkingSpot::floorNumber)
                    .thenComparingInt(ParkingSpot::spotNumber);

    @Override
    public List<ParkingSpot> candidates(List<ParkingFloor> floors, Vehicle vehicle) {
        return floors.stream()
                .flatMap(floor -> floor.spots().stream())
                .filter(spot -> spot.isFree() && spot.canFit(vehicle))
                .sorted(SMALLEST_THEN_NEAREST)
                .toList();
    }
}
