package com.akhil.lld.parkinglot.allocation;

import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.ParkingSpot;
import com.akhil.lld.parkinglot.model.Vehicle;
import com.akhil.lld.parkinglot.model.VehicleType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpotAllocationStrategyTest {

    // Floor 0 has only a large spot, floor 1 has a small spot.
    private final List<ParkingFloor> floors = List.of(
            ParkingFloor.withSpots(0, 0, 0, 1),
            ParkingFloor.withSpots(1, 1, 0, 0));

    private final Vehicle motorcycle = new Vehicle("HR26M7", VehicleType.MOTORCYCLE);

    @Test
    void nearestStrategyPrefersLowerFloorEvenIfSpotIsBig() {
        List<ParkingSpot> candidates = new NearestSpotStrategy().candidates(floors, motorcycle);

        assertEquals(List.of("F0-1", "F1-1"), ids(candidates));
    }

    @Test
    void bestFitStrategyKeepsLargeSpotsForLargeVehicles() {
        List<ParkingSpot> candidates = new BestFitSpotStrategy().candidates(floors, motorcycle);

        assertEquals(List.of("F1-1", "F0-1"), ids(candidates));
    }

    @Test
    void strategiesSkipOccupiedAndTooSmallSpots() {
        Vehicle truck = new Vehicle("UP16T1", VehicleType.TRUCK);
        floors.get(0).spots().get(0).tryOccupy(new Vehicle("UP16T0", VehicleType.TRUCK));

        assertTrue(new NearestSpotStrategy().candidates(floors, truck).isEmpty());
        assertTrue(new BestFitSpotStrategy().candidates(floors, truck).isEmpty());
    }

    private static List<String> ids(List<ParkingSpot> spots) {
        return spots.stream().map(ParkingSpot::id).toList();
    }
}
