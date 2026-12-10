package com.akhil.lld.parkinglot;

import com.akhil.lld.parkinglot.allocation.BestFitSpotStrategy;
import com.akhil.lld.parkinglot.exception.ParkingFullException;
import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.Receipt;
import com.akhil.lld.parkinglot.model.SpotSize;
import com.akhil.lld.parkinglot.model.Ticket;
import com.akhil.lld.parkinglot.model.Vehicle;
import com.akhil.lld.parkinglot.model.VehicleType;
import com.akhil.lld.parkinglot.pricing.GracePeriodPricing;
import com.akhil.lld.parkinglot.pricing.HourlyPricingStrategy;
import com.akhil.lld.parkinglot.pricing.PricingStrategy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Small console walkthrough. Run with {@code ./mvnw -pl parking-lot compile exec:java}.
 */
public final class ParkingLotDemo {

    public static void main(String[] args) {
        PricingStrategy pricing = new GracePeriodPricing(
                new HourlyPricingStrategy(Map.of(
                        VehicleType.MOTORCYCLE, new BigDecimal("20"),
                        VehicleType.CAR, new BigDecimal("40"),
                        VehicleType.TRUCK, new BigDecimal("100"))),
                Duration.ofMinutes(10));

        ParkingLot lot = new ParkingLot(
                List.of(ParkingFloor.withSpots(0, 1, 2, 1), ParkingFloor.withSpots(1, 2, 2, 0)),
                new BestFitSpotStrategy(),
                pricing,
                Clock.systemDefaultZone());

        Ticket bike = lot.park(new Vehicle("HR26AB1001", VehicleType.MOTORCYCLE));
        Ticket car = lot.park(new Vehicle("DL3CAF2002", VehicleType.CAR));
        Ticket truck = lot.park(new Vehicle("UP16T3003", VehicleType.TRUCK));
        System.out.println("Parked " + bike.vehicle().licensePlate() + " at " + bike.spot());
        System.out.println("Parked " + car.vehicle().licensePlate() + " at " + car.spot());
        System.out.println("Parked " + truck.vehicle().licensePlate() + " at " + truck.spot());

        try {
            lot.park(new Vehicle("UP16T4004", VehicleType.TRUCK));
        } catch (ParkingFullException e) {
            System.out.println("Second truck turned away: " + e.getMessage());
        }

        System.out.println("Free medium spots: " + lot.freeSpotCount(SpotSize.MEDIUM));

        Receipt receipt = lot.unpark(car.id());
        System.out.println("Car left after " + receipt.parkedFor().toSeconds()
                + "s and paid " + receipt.fee() + " (inside the grace period)");
    }

    private ParkingLotDemo() {
    }
}
