package com.akhil.lld.parkinglot;

import com.akhil.lld.parkinglot.allocation.SpotAllocationStrategy;
import com.akhil.lld.parkinglot.exception.InvalidTicketException;
import com.akhil.lld.parkinglot.exception.ParkingFullException;
import com.akhil.lld.parkinglot.exception.VehicleAlreadyParkedException;
import com.akhil.lld.parkinglot.model.ParkingFloor;
import com.akhil.lld.parkinglot.model.ParkingSpot;
import com.akhil.lld.parkinglot.model.Receipt;
import com.akhil.lld.parkinglot.model.SpotSize;
import com.akhil.lld.parkinglot.model.Ticket;
import com.akhil.lld.parkinglot.model.Vehicle;
import com.akhil.lld.parkinglot.pricing.PricingStrategy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Facade used by the entry and exit gates. It owns the floors and active tickets
 * and delegates the two decisions that change most often (where to park and how
 * much to charge) to strategies passed in through the constructor.
 */
public final class ParkingLot {

    private final List<ParkingFloor> floors;
    private final SpotAllocationStrategy allocationStrategy;
    private final PricingStrategy pricingStrategy;
    private final Clock clock;

    private final Map<String, Ticket> activeTickets = new ConcurrentHashMap<>();
    private final Set<String> parkedPlates = ConcurrentHashMap.newKeySet();
    private final AtomicLong ticketSequence = new AtomicLong();

    public ParkingLot(List<ParkingFloor> floors,
                      SpotAllocationStrategy allocationStrategy,
                      PricingStrategy pricingStrategy,
                      Clock clock) {
        if (floors.isEmpty()) {
            throw new IllegalArgumentException("a parking lot needs at least one floor");
        }
        this.floors = List.copyOf(floors);
        this.allocationStrategy = Objects.requireNonNull(allocationStrategy);
        this.pricingStrategy = Objects.requireNonNull(pricingStrategy);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Assigns a spot and issues a ticket.
     *
     * @throws VehicleAlreadyParkedException if the same plate is already inside
     * @throws ParkingFullException          if no free spot fits the vehicle
     */
    public Ticket park(Vehicle vehicle) {
        String plate = vehicle.licensePlate();
        if (!parkedPlates.add(plate)) {
            throw new VehicleAlreadyParkedException(plate);
        }
        boolean parked = false;
        try {
            for (ParkingSpot spot : allocationStrategy.candidates(floors, vehicle)) {
                // Another thread may have taken this spot after the strategy looked at it.
                if (spot.tryOccupy(vehicle)) {
                    Ticket ticket = new Ticket("T" + ticketSequence.incrementAndGet(), vehicle, spot, clock.instant());
                    activeTickets.put(ticket.id(), ticket);
                    parked = true;
                    return ticket;
                }
            }
            throw new ParkingFullException(vehicle.type());
        } finally {
            if (!parked) {
                parkedPlates.remove(plate);
            }
        }
    }

    /**
     * Closes the ticket, frees the spot and returns the fee.
     *
     * @throws InvalidTicketException if the ticket is unknown or was already used
     */
    public Receipt unpark(String ticketId) {
        Ticket ticket = activeTickets.remove(ticketId);
        if (ticket == null) {
            throw new InvalidTicketException(ticketId);
        }
        Instant exitTime = clock.instant();
        Duration parkedFor = Duration.between(ticket.entryTime(), exitTime);
        BigDecimal fee = pricingStrategy.calculateFee(ticket.vehicle().type(), parkedFor);

        ticket.spot().release();
        parkedPlates.remove(ticket.vehicle().licensePlate());
        return new Receipt(ticket, exitTime, parkedFor, fee);
    }

    public long freeSpotCount(SpotSize size) {
        return floors.stream().mapToLong(floor -> floor.freeSpotCount(size)).sum();
    }

    public int activeTicketCount() {
        return activeTickets.size();
    }
}
