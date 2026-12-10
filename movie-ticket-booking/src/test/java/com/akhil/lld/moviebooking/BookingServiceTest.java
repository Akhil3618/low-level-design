package com.akhil.lld.moviebooking;

import com.akhil.lld.moviebooking.exception.HoldExpiredException;
import com.akhil.lld.moviebooking.exception.InvalidBookingStateException;
import com.akhil.lld.moviebooking.exception.NotFoundException;
import com.akhil.lld.moviebooking.exception.SeatUnavailableException;
import com.akhil.lld.moviebooking.lock.InMemorySeatLockProvider;
import com.akhil.lld.moviebooking.model.Booking;
import com.akhil.lld.moviebooking.model.BookingStatus;
import com.akhil.lld.moviebooking.model.Movie;
import com.akhil.lld.moviebooking.model.Screen;
import com.akhil.lld.moviebooking.model.SeatCategory;
import com.akhil.lld.moviebooking.model.Show;
import com.akhil.lld.moviebooking.payment.PaymentResult;
import com.akhil.lld.moviebooking.pricing.CategoryPricingStrategy;
import com.akhil.lld.moviebooking.repository.InMemoryBookingRepository;
import com.akhil.lld.moviebooking.repository.InMemoryShowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    private static final String SHOW_ID = "SH1";

    private MutableClock clock;
    private boolean paymentShouldSucceed;
    private BookingService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-07T12:00:00Z"));
        paymentShouldSucceed = true;

        Map<Character, SeatCategory> rows = new LinkedHashMap<>();
        rows.put('A', SeatCategory.REGULAR);
        rows.put('B', SeatCategory.PREMIUM);
        InMemoryShowRepository shows = new InMemoryShowRepository();
        shows.save(new Show(SHOW_ID, new Movie("M1", "Test Movie", 120),
                Screen.withRows("S1", "Audi 1", 3, rows), LocalDateTime.of(2026, 1, 7, 18, 0)));

        service = new BookingService(
                shows,
                new InMemoryBookingRepository(),
                new InMemorySeatLockProvider(Duration.ofMinutes(5), clock),
                new CategoryPricingStrategy(Map.of(
                        SeatCategory.REGULAR, new BigDecimal("200"),
                        SeatCategory.PREMIUM, new BigDecimal("300"),
                        SeatCategory.RECLINER, new BigDecimal("500"))),
                (bookingId, amount) -> paymentShouldSucceed
                        ? PaymentResult.success("PAY-" + bookingId)
                        : PaymentResult.failure("card declined"));
    }

    @Test
    void holdThenConfirmBooksTheSeats() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("A1", "B1"), "riya");
        assertEquals(BookingStatus.PENDING, booking.status());
        assertEquals(0, new BigDecimal("500").compareTo(booking.amount()));

        Booking confirmed = service.confirm(booking.id(), "riya");

        assertEquals(BookingStatus.CONFIRMED, confirmed.status());
        assertEquals("PAY-" + booking.id(), confirmed.paymentReference().orElseThrow());
        assertEquals(List.of("A2", "A3", "B2", "B3"), service.availableSeatIds(SHOW_ID));
    }

    @Test
    void heldSeatsCannotBeHeldByAnotherUser() {
        service.holdSeats(SHOW_ID, List.of("A1"), "riya");

        assertThrows(SeatUnavailableException.class, () -> service.holdSeats(SHOW_ID, List.of("A1"), "kabir"));
    }

    @Test
    void holdIsAllOrNothing() {
        service.holdSeats(SHOW_ID, List.of("A1"), "riya");

        assertThrows(SeatUnavailableException.class,
                () -> service.holdSeats(SHOW_ID, List.of("A2", "A1"), "kabir"));
        assertTrue(service.availableSeatIds(SHOW_ID).contains("A2"));
    }

    @Test
    void bookedSeatsCannotBeHeldAgain() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("A1"), "riya");
        service.confirm(booking.id(), "riya");

        assertThrows(SeatUnavailableException.class, () -> service.holdSeats(SHOW_ID, List.of("A1"), "kabir"));
    }

    @Test
    void expiredHoldFreesTheSeatForOthers() {
        service.holdSeats(SHOW_ID, List.of("A1"), "riya");

        clock.advance(Duration.ofMinutes(5));

        Booking kabirs = service.holdSeats(SHOW_ID, List.of("A1"), "kabir");
        assertEquals(BookingStatus.PENDING, kabirs.status());
    }

    @Test
    void confirmingAfterTheHoldRunsOutFails() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("A1"), "riya");
        clock.advance(Duration.ofMinutes(6));

        assertThrows(HoldExpiredException.class, () -> service.confirm(booking.id(), "riya"));
        assertEquals(BookingStatus.EXPIRED, booking.status());
    }

    @Test
    void failedPaymentReleasesTheSeats() {
        paymentShouldSucceed = false;
        Booking booking = service.holdSeats(SHOW_ID, List.of("B1"), "riya");

        Booking result = service.confirm(booking.id(), "riya");

        assertEquals(BookingStatus.FAILED, result.status());
        assertTrue(service.availableSeatIds(SHOW_ID).contains("B1"));
    }

    @Test
    void cancellingAConfirmedBookingReleasesTheSeats() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("B1"), "riya");
        service.confirm(booking.id(), "riya");

        service.cancel(booking.id(), "riya");

        assertEquals(BookingStatus.CANCELLED, booking.status());
        assertTrue(service.availableSeatIds(SHOW_ID).contains("B1"));
    }

    @Test
    void bookingCannotBeConfirmedTwice() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("A1"), "riya");
        service.confirm(booking.id(), "riya");

        assertThrows(InvalidBookingStateException.class, () -> service.confirm(booking.id(), "riya"));
    }

    @Test
    void onlyTheOwnerCanConfirm() {
        Booking booking = service.holdSeats(SHOW_ID, List.of("A1"), "riya");

        assertThrows(NotFoundException.class, () -> service.confirm(booking.id(), "kabir"));
    }

    @Test
    void unknownSeatIsRejected() {
        assertThrows(NotFoundException.class, () -> service.holdSeats(SHOW_ID, List.of("Z9"), "riya"));
    }

    @Test
    void onlyOneOfManyConcurrentUsersGetsTheSameSeat() throws Exception {
        int users = 20;
        CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<Boolean>> attempts = new ArrayList<>();
            for (int i = 0; i < users; i++) {
                String userId = "user-" + i;
                Callable<Boolean> attempt = () -> {
                    gate.await();
                    try {
                        service.holdSeats(SHOW_ID, List.of("B2"), userId);
                        return true;
                    } catch (SeatUnavailableException e) {
                        return false;
                    }
                };
                attempts.add(pool.submit(attempt));
            }
            gate.countDown();

            int winners = 0;
            for (Future<Boolean> attempt : attempts) {
                if (attempt.get()) {
                    winners++;
                }
            }
            assertEquals(1, winners);
            assertFalse(service.availableSeatIds(SHOW_ID).contains("B2"));
        } finally {
            pool.shutdownNow();
        }
    }
}
