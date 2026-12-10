package com.akhil.lld.parkinglot;

import com.akhil.lld.parkinglot.allocation.NearestSpotStrategy;
import com.akhil.lld.parkinglot.exception.InvalidTicketException;
import com.akhil.lld.parkinglot.exception.ParkingFullException;
import com.akhil.lld.parkinglot.exception.VehicleAlreadyParkedException;
import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.Receipt;
import com.akhil.lld.parkinglot.model.SpotSize;
import com.akhil.lld.parkinglot.model.Ticket;
import com.akhil.lld.parkinglot.model.Vehicle;
import com.akhil.lld.parkinglot.model.VehicleType;
import com.akhil.lld.parkinglot.pricing.HourlyPricingStrategy;
import com.akhil.lld.parkinglot.pricing.PricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParkingLotTest {

    private static final Instant OPENING_TIME = Instant.parse("2026-01-10T09:00:00Z");

    private final PricingStrategy pricing = new HourlyPricingStrategy(Map.of(
            VehicleType.MOTORCYCLE, new BigDecimal("10"),
            VehicleType.CAR, new BigDecimal("20"),
            VehicleType.TRUCK, new BigDecimal("50")));

    private MutableClock clock;
    private ParkingLot lot;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(OPENING_TIME);
        // Floor 0: F0-1 small, F0-2 and F0-3 medium, F0-4 large
        // Floor 1: F1-1 small, F1-2 medium, F1-3 large
        lot = new ParkingLot(
                List.of(ParkingFloor.withSpots(0, 1, 2, 1), ParkingFloor.withSpots(1, 1, 1, 1)),
                new NearestSpotStrategy(),
                pricing,
                clock);
    }

    @Test
    void parksCarInNearestSpotThatFits() {
        Ticket ticket = lot.park(car("DL01AB1234"));

        assertEquals("F0-2", ticket.spot().id());
        assertEquals(OPENING_TIME, ticket.entryTime());
        assertEquals(1, lot.activeTicketCount());
    }

    @Test
    void motorcycleTakesBiggerSpotWhenSmallOnesAreTaken() {
        lot.park(motorcycle("HR01M1"));
        Ticket second = lot.park(motorcycle("HR01M2"));

        assertEquals("F0-2", second.spot().id());
    }

    @Test
    void trucksOnlyUseLargeSpots() {
        assertEquals("F0-4", lot.park(truck("UP01T1")).spot().id());
        assertEquals("F1-3", lot.park(truck("UP01T2")).spot().id());

        assertThrows(ParkingFullException.class, () -> lot.park(truck("UP01T3")));
    }

    @Test
    void sameVehicleCannotParkTwice() {
        lot.park(car("DL01AB1234"));

        assertThrows(VehicleAlreadyParkedException.class, () -> lot.park(car("dl01ab1234")));
    }

    @Test
    void rejectedVehicleCanTryAgainOnceASpotFrees() {
        Ticket first = lot.park(truck("UP01T1"));
        lot.park(truck("UP01T2"));
        assertThrows(ParkingFullException.class, () -> lot.park(truck("UP01T3")));

        lot.unpark(first.id());

        assertEquals("F0-4", lot.park(truck("UP01T3")).spot().id());
    }

    @Test
    void unparkChargesEveryStartedHourAndFreesTheSpot() {
        Ticket ticket = lot.park(car("DL01AB1234"));
        long freeMediumWhileParked = lot.freeSpotCount(SpotSize.MEDIUM);

        clock.advance(Duration.ofMinutes(130));
        Receipt receipt = lot.unpark(ticket.id());

        assertEquals(0, new BigDecimal("60").compareTo(receipt.fee()), "3 started hours at 20");
        assertEquals(Duration.ofMinutes(130), receipt.parkedFor());
        assertEquals(freeMediumWhileParked + 1, lot.freeSpotCount(SpotSize.MEDIUM));
        assertEquals(0, lot.activeTicketCount());
    }

    @Test
    void ticketCannotBeUsedTwice() {
        Ticket ticket = lot.park(car("DL01AB1234"));
        lot.unpark(ticket.id());

        assertThrows(InvalidTicketException.class, () -> lot.unpark(ticket.id()));
    }

    @Test
    void vehicleCanComeBackAfterLeaving() {
        Ticket first = lot.park(car("DL01AB1234"));
        lot.unpark(first.id());

        Ticket second = lot.park(car("DL01AB1234"));

        assertEquals(first.spot().id(), second.spot().id());
    }

    @Test
    void concurrentArrivalsNeverShareASpot() throws Exception {
        ParkingLot tenSpotLot = new ParkingLot(
                List.of(ParkingFloor.withSpots(0, 0, 10, 0)), new NearestSpotStrategy(), pricing, clock);
        int arrivingCars = 50;
        CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<Ticket>> results = new ArrayList<>();
            for (int i = 0; i < arrivingCars; i++) {
                String plate = "CAR" + i;
                Callable<Ticket> arrival = () -> {
                    gate.await();
                    try {
                        return tenSpotLot.park(car(plate));
                    } catch (ParkingFullException e) {
                        return null;
                    }
                };
                results.add(pool.submit(arrival));
            }
            gate.countDown();

            List<Ticket> tickets = new ArrayList<>();
            for (Future<Ticket> result : results) {
                tickets.add(result.get());
            }
            List<Ticket> issued = tickets.stream().filter(Objects::nonNull).toList();

            assertEquals(10, issued.size());
            assertEquals(10, issued.stream().map(t -> t.spot().id()).collect(Collectors.toSet()).size());
        } finally {
            pool.shutdownNow();
        }
    }

    private static Vehicle car(String plate) {
        return new Vehicle(plate, VehicleType.CAR);
    }

    private static Vehicle motorcycle(String plate) {
        return new Vehicle(plate, VehicleType.MOTORCYCLE);
    }

    private static Vehicle truck(String plate) {
        return new Vehicle(plate, VehicleType.TRUCK);
    }
}
