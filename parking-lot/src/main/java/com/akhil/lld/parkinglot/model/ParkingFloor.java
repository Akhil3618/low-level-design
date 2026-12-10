package com.akhil.lld.parkinglot.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A floor of the lot. Spots are kept sorted by spot number, which the
 * allocation strategies treat as "distance from the entrance".
 */
public final class ParkingFloor {

    private final int number;
    private final List<ParkingSpot> spots;

    public ParkingFloor(int number, List<ParkingSpot> spots) {
        if (spots.stream().anyMatch(spot -> spot.floorNumber() != number)) {
            throw new IllegalArgumentException("every spot must belong to floor " + number);
        }
        this.number = number;
        this.spots = spots.stream()
                .sorted(Comparator.comparingInt(ParkingSpot::spotNumber))
                .toList();
    }

    /**
     * Factory method that lays out a floor with small spots nearest the entrance,
     * then medium spots, then large spots.
     */
    public static ParkingFloor withSpots(int number, int small, int medium, int large) {
        if (small < 0 || medium < 0 || large < 0) {
            throw new IllegalArgumentException("spot counts must not be negative");
        }
        List<ParkingSpot> spots = new ArrayList<>();
        int next = 1;
        for (int i = 0; i < small; i++) {
            spots.add(new ParkingSpot(number, next++, SpotSize.SMALL));
        }
        for (int i = 0; i < medium; i++) {
            spots.add(new ParkingSpot(number, next++, SpotSize.MEDIUM));
        }
        for (int i = 0; i < large; i++) {
            spots.add(new ParkingSpot(number, next++, SpotSize.LARGE));
        }
        return new ParkingFloor(number, spots);
    }

    public int number() {
        return number;
    }

    public List<ParkingSpot> spots() {
        return spots;
    }

    public long freeSpotCount(SpotSize size) {
        return spots.stream()
                .filter(spot -> spot.size() == size && spot.isFree())
                .count();
    }
}
