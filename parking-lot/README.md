# Parking lot

## Requirements

1. The lot has one or more floors. Each floor has small, medium and large spots.
2. A motorcycle needs a small spot, a car needs a medium spot and a truck needs a large spot. A vehicle may use a bigger spot than it needs, never a smaller one.
3. At the entry gate the system picks a spot and issues a ticket. If no spot fits, the vehicle is turned away.
4. The same vehicle cannot be inside twice at the same time.
5. At the exit gate the driver hands back the ticket and pays a fee based on vehicle type and time parked. The spot becomes free again.
6. The rule for picking a spot and the rule for pricing must be replaceable without editing the core classes.
7. Two vehicles arriving at the same moment must never be given the same spot.

## Class diagram

```mermaid
classDiagram
    class ParkingLot {
        -List~ParkingFloor~ floors
        -Map~String, Ticket~ activeTickets
        +park(Vehicle) Ticket
        +unpark(String ticketId) Receipt
        +freeSpotCount(SpotSize) long
    }
    class ParkingFloor {
        -int number
        -List~ParkingSpot~ spots
        +withSpots(int, int, int, int)$ ParkingFloor
        +freeSpotCount(SpotSize) long
    }
    class ParkingSpot {
        -String id
        -SpotSize size
        -AtomicReference~Vehicle~ parkedVehicle
        +tryOccupy(Vehicle) boolean
        +release()
        +canFit(Vehicle) boolean
    }
    class Vehicle {
        <<record>>
        String licensePlate
        VehicleType type
    }
    class Ticket {
        <<record>>
        String id
        Vehicle vehicle
        ParkingSpot spot
        Instant entryTime
    }
    class Receipt {
        <<record>>
        Ticket ticket
        Duration parkedFor
        BigDecimal fee
    }
    class SpotAllocationStrategy {
        <<interface>>
        +candidates(List~ParkingFloor~, Vehicle) List~ParkingSpot~
    }
    class PricingStrategy {
        <<interface>>
        +calculateFee(VehicleType, Duration) BigDecimal
    }
    class VehicleType {
        <<enumeration>>
        MOTORCYCLE
        CAR
        TRUCK
    }
    class SpotSize {
        <<enumeration>>
        SMALL
        MEDIUM
        LARGE
    }

    ParkingLot "1" *-- "many" ParkingFloor
    ParkingFloor "1" *-- "many" ParkingSpot
    ParkingLot --> SpotAllocationStrategy
    ParkingLot --> PricingStrategy
    ParkingLot ..> Ticket : issues
    ParkingLot ..> Receipt : returns
    SpotAllocationStrategy <|.. NearestSpotStrategy
    SpotAllocationStrategy <|.. BestFitSpotStrategy
    PricingStrategy <|.. HourlyPricingStrategy
    PricingStrategy <|.. GracePeriodPricing
    GracePeriodPricing o-- PricingStrategy : wraps
    Vehicle --> VehicleType
    ParkingSpot --> SpotSize
```

## Design patterns

| Pattern | Where | Why |
|---|---|---|
| Strategy | `SpotAllocationStrategy` with `NearestSpotStrategy` and `BestFitSpotStrategy` | Spot choice is a business rule that changes. Nearest first is quick for drivers, best fit keeps large spots free for trucks. |
| Strategy | `PricingStrategy` with `HourlyPricingStrategy` | Pricing changes more often than anything else in a parking system. |
| Decorator | `GracePeriodPricing` | Adds "first N minutes free" on top of any pricing strategy without touching it. |
| Facade | `ParkingLot` | Entry and exit gates only call `park` and `unpark`. Floors, spots and strategies stay hidden. |
| Factory method | `ParkingFloor.withSpots` | Builds a floor layout from three counts so callers do not number spots by hand. |

## Design decisions

**Concurrency without a global lock.** Each `ParkingSpot` keeps its vehicle in an `AtomicReference`, and `tryOccupy` uses `compareAndSet`. The allocation strategy returns a ranked list of candidate spots. If another thread takes the first candidate in between, `park` simply tries the next one. A set of parked plates stops the same vehicle from being parked twice. `ParkingLotTest.concurrentArrivalsNeverShareASpot` sends 50 cars at a 10 spot lot from 8 threads and checks that exactly 10 tickets are issued for 10 different spots.

**Time is injected.** `ParkingLot` takes a `java.time.Clock`. Tests use a small `MutableClock` to move time forward by two hours instead of waiting.

**Money uses `BigDecimal`.** Every started hour is billed and the minimum charge is one hour.

## Possible extensions

- Display boards at each floor that update when a spot is taken or freed (Observer).
- Reserved spots, for example electric vehicle charging spots, as another spot type.
- Payment at the exit gate through a `PaymentGateway` interface, similar to the movie booking module.

## Run

```bash
./mvnw -pl parking-lot test
./mvnw -pl parking-lot compile exec:java
```
