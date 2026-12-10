package com.akhil.lld.moviebooking;

import com.akhil.lld.moviebooking.exception.SeatUnavailableException;
import com.akhil.lld.moviebooking.lock.InMemorySeatLockProvider;
import com.akhil.lld.moviebooking.model.Booking;
import com.akhil.lld.moviebooking.model.Movie;
import com.akhil.lld.moviebooking.model.Screen;
import com.akhil.lld.moviebooking.model.SeatCategory;
import com.akhil.lld.moviebooking.model.Show;
import com.akhil.lld.moviebooking.payment.PaymentResult;
import com.akhil.lld.moviebooking.pricing.CategoryPricingStrategy;
import com.akhil.lld.moviebooking.pricing.WeekendSurchargePricing;
import com.akhil.lld.moviebooking.repository.InMemoryBookingRepository;
import com.akhil.lld.moviebooking.repository.InMemoryShowRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Console walkthrough. Run with {@code ./mvnw -pl movie-ticket-booking compile exec:java}.
 */
public final class MovieBookingDemo {

    public static void main(String[] args) {
        Map<Character, SeatCategory> rows = new LinkedHashMap<>();
        rows.put('A', SeatCategory.REGULAR);
        rows.put('B', SeatCategory.PREMIUM);
        rows.put('C', SeatCategory.RECLINER);
        Screen audi1 = Screen.withRows("S1", "Audi 1", 4, rows);

        InMemoryShowRepository shows = new InMemoryShowRepository();
        Show evening = shows.save(new Show("SH1", new Movie("M1", "The Long Monsoon", 140),
                audi1, LocalDateTime.of(2026, 1, 10, 19, 30)));

        BookingService service = new BookingService(
                shows,
                new InMemoryBookingRepository(),
                new InMemorySeatLockProvider(Duration.ofMinutes(5), Clock.systemDefaultZone()),
                new WeekendSurchargePricing(new CategoryPricingStrategy(Map.of(
                        SeatCategory.REGULAR, new BigDecimal("180"),
                        SeatCategory.PREMIUM, new BigDecimal("250"),
                        SeatCategory.RECLINER, new BigDecimal("450"))), new BigDecimal("10")),
                (bookingId, amount) -> PaymentResult.success("PAY-" + bookingId));

        Booking held = service.holdSeats(evening.id(), List.of("B2", "B3"), "user-1");
        System.out.println("user-1 holds " + held.seatIds() + " for " + held.amount() + " (Saturday show, 10% extra)");

        try {
            service.holdSeats(evening.id(), List.of("B3", "B4"), "user-2");
        } catch (SeatUnavailableException e) {
            System.out.println("user-2 blocked: " + e.getMessage());
        }

        Booking confirmed = service.confirm(held.id(), "user-1");
        System.out.println("Booking " + confirmed.id() + " is " + confirmed.status()
                + ", payment ref " + confirmed.paymentReference().orElse("-"));
        System.out.println("Seats still open: " + service.availableSeatIds(evening.id()));
    }

    private MovieBookingDemo() {
    }
}
