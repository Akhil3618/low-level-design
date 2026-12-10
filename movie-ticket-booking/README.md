# Movie ticket booking

The booking core of a ticketing site: pick seats for a show, hold them while you pay, then confirm.

## Requirements

1. A screen has a fixed seat layout. Each seat has a category (regular, premium, recliner) with its own price.
2. A show is one screening of a movie on a screen at a given time. Users can list the shows of a movie and see which seats are still open.
3. When a user selects seats, the seats are held for a few minutes (5 in the demo). Nobody else can hold them in that time.
4. Holding is all or nothing. If one selected seat is taken, none of them are held.
5. The user confirms the booking within the hold time. The system charges the payment gateway:
   - payment succeeds: the booking is confirmed and the seats are booked for good
   - payment fails: the booking is marked failed and the seats are released
6. If the hold runs out before confirmation, the booking expires and the seats become available again.
7. A user can cancel a pending or confirmed booking, which releases the seats.
8. Only the user who made a booking can confirm or cancel it.
9. When many users try to grab the same seat at once, exactly one succeeds.

## Class diagram

```mermaid
classDiagram
    class BookingService {
        +showsForMovie(String movieId) List~Show~
        +availableSeatIds(String showId) List~String~
        +holdSeats(String showId, List~String~ seatIds, String userId) Booking
        +confirm(String bookingId, String userId) Booking
        +cancel(String bookingId, String userId) Booking
    }
    class SeatLockProvider {
        <<interface>>
        +lockSeats(String showId, Collection~String~ seatIds, String userId)
        +isLockedBy(String showId, String seatId, String userId) boolean
        +unlockSeats(String showId, Collection~String~ seatIds, String userId)
        +lockedSeatIds(String showId) Set~String~
    }
    class PricingStrategy {
        <<interface>>
        +price(Show, List~Seat~) BigDecimal
    }
    class PaymentGateway {
        <<interface>>
        +charge(String bookingId, BigDecimal amount) PaymentResult
    }
    class ShowRepository {
        <<interface>>
        +save(Show) Show
        +findById(String) Optional~Show~
        +findByMovieId(String) List~Show~
    }
    class BookingRepository {
        <<interface>>
        +save(Booking) Booking
        +findById(String) Optional~Booking~
    }
    class Booking {
        -String id
        -List~Seat~ seats
        -BigDecimal amount
        -BookingStatus status
        +moveTo(BookingStatus)
        +confirm(String paymentReference)
    }
    class BookingStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        FAILED
        EXPIRED
        CANCELLED
        +canMoveTo(BookingStatus) boolean
    }
    class Show {
        <<record>>
        String id
        Movie movie
        Screen screen
        LocalDateTime startTime
    }
    class Screen {
        -Map~String, Seat~ seatsById
        +seat(String) Optional~Seat~
    }
    class Seat {
        <<record>>
        String id
        SeatCategory category
    }

    BookingService --> SeatLockProvider
    BookingService --> PricingStrategy
    BookingService --> PaymentGateway
    BookingService --> ShowRepository
    BookingService --> BookingRepository
    SeatLockProvider <|.. InMemorySeatLockProvider
    PricingStrategy <|.. CategoryPricingStrategy
    PricingStrategy <|.. WeekendSurchargePricing
    WeekendSurchargePricing o-- PricingStrategy : wraps
    ShowRepository <|.. InMemoryShowRepository
    BookingRepository <|.. InMemoryBookingRepository
    Booking --> BookingStatus
    Booking *-- "many" Seat
    Show --> Screen
    Screen *-- "many" Seat
```

### Booking states

```mermaid
stateDiagram-v2
    [*] --> PENDING : holdSeats
    PENDING --> CONFIRMED : payment ok
    PENDING --> FAILED : payment declined
    PENDING --> EXPIRED : hold ran out
    PENDING --> CANCELLED : user cancels
    CONFIRMED --> CANCELLED : user cancels
```

## Design patterns

| Pattern | Where | Why |
|---|---|---|
| Strategy | `PricingStrategy` with `CategoryPricingStrategy` | Ticket pricing rules change often and differ by cinema. |
| Decorator | `WeekendSurchargePricing` | Adds a weekend percentage on top of any base pricing. |
| Repository | `ShowRepository`, `BookingRepository` | The service does not care where shows and bookings are stored. The in memory versions could be replaced by database backed ones. |
| Adapter (port) | `PaymentGateway` | The service talks to one small interface. A real provider would be wrapped in an adapter that implements it. Tests pass a lambda. |
| State machine on an enum | `BookingStatus.canMoveTo` | All allowed status changes are in one place, so for example a failed booking can never be cancelled or confirmed. |

## Design decisions

**Seat holds.** `InMemorySeatLockProvider` keeps locks per show, each with an expiry time from an injected `Clock`. Each show's lock map has its own monitor, so holds for different shows never wait on each other. Expired locks are treated as missing and get overwritten on the next hold, so no cleanup thread is needed. The lock provider is an interface, so a version backed by a shared store such as Redis could replace it if the service ran on several machines.

**No double booking.** On confirmation the seats are added to the booked set before the lock is released, so there is never a moment when a seat is neither locked nor booked. `BookingServiceTest.onlyOneOfManyConcurrentUsersGetsTheSameSeat` has 20 users race for one seat and checks that exactly one hold succeeds.

**Known simplifications.**
- The hold could in theory run out while the payment call is in progress. A production system would extend the hold before charging, or refund when this happens.
- Cancelling a confirmed booking releases the seats but does not issue a refund. Refunds would go through the payment gateway.

## Run

```bash
./mvnw -pl movie-ticket-booking test
./mvnw -pl movie-ticket-booking compile exec:java
```
