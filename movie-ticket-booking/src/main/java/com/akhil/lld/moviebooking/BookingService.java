package com.akhil.lld.moviebooking;

import com.akhil.lld.moviebooking.exception.HoldExpiredException;
import com.akhil.lld.moviebooking.exception.InvalidBookingStateException;
import com.akhil.lld.moviebooking.exception.NotFoundException;
import com.akhil.lld.moviebooking.exception.SeatUnavailableException;
import com.akhil.lld.moviebooking.lock.SeatLockProvider;
import com.akhil.lld.moviebooking.model.Booking;
import com.akhil.lld.moviebooking.model.BookingStatus;
import com.akhil.lld.moviebooking.model.Seat;
import com.akhil.lld.moviebooking.model.Show;
import com.akhil.lld.moviebooking.payment.PaymentGateway;
import com.akhil.lld.moviebooking.payment.PaymentResult;
import com.akhil.lld.moviebooking.pricing.PricingStrategy;
import com.akhil.lld.moviebooking.repository.BookingRepository;
import com.akhil.lld.moviebooking.repository.ShowRepository;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Booking flow in two steps, like most ticketing sites:
 * <ol>
 *     <li>{@link #holdSeats} locks the seats for a few minutes and creates a PENDING booking.</li>
 *     <li>{@link #confirm} charges the user and marks the seats as booked.</li>
 * </ol>
 * All dependencies are interfaces passed in through the constructor, so tests can swap
 * the payment gateway or lock provider without touching this class.
 */
public final class BookingService {

    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final SeatLockProvider seatLockProvider;
    private final PricingStrategy pricingStrategy;
    private final PaymentGateway paymentGateway;

    private final Map<String, Set<String>> bookedSeatsByShow = new ConcurrentHashMap<>();
    private final AtomicLong bookingSequence = new AtomicLong();

    public BookingService(ShowRepository showRepository,
                          BookingRepository bookingRepository,
                          SeatLockProvider seatLockProvider,
                          PricingStrategy pricingStrategy,
                          PaymentGateway paymentGateway) {
        this.showRepository = showRepository;
        this.bookingRepository = bookingRepository;
        this.seatLockProvider = seatLockProvider;
        this.pricingStrategy = pricingStrategy;
        this.paymentGateway = paymentGateway;
    }

    public List<Show> showsForMovie(String movieId) {
        return showRepository.findByMovieId(movieId);
    }

    /**
     * Seats that are neither booked nor held by someone right now, in layout order.
     */
    public List<String> availableSeatIds(String showId) {
        Show show = findShow(showId);
        Set<String> booked = bookedSeats(showId);
        Set<String> held = seatLockProvider.lockedSeatIds(showId);
        return show.screen().seats().stream()
                .map(Seat::id)
                .filter(seatId -> !booked.contains(seatId) && !held.contains(seatId))
                .toList();
    }

    public Booking holdSeats(String showId, List<String> seatIds, String userId) {
        Show show = findShow(showId);
        if (seatIds.isEmpty()) {
            throw new IllegalArgumentException("select at least one seat");
        }
        if (new HashSet<>(seatIds).size() != seatIds.size()) {
            throw new IllegalArgumentException("a seat is selected more than once");
        }
        List<Seat> seats = seatIds.stream()
                .map(seatId -> show.screen().seat(seatId)
                        .orElseThrow(() -> new NotFoundException("Seat", seatId)))
                .toList();

        seatLockProvider.lockSeats(showId, seatIds, userId);
        Set<String> booked = bookedSeats(showId);
        for (String seatId : seatIds) {
            if (booked.contains(seatId)) {
                seatLockProvider.unlockSeats(showId, seatIds, userId);
                throw new SeatUnavailableException(showId, seatId);
            }
        }

        BigDecimal amount = pricingStrategy.price(show, seats);
        Booking booking = new Booking("B" + bookingSequence.incrementAndGet(), showId, userId, seats, amount);
        return bookingRepository.save(booking);
    }

    /**
     * Charges the user and books the seats if the hold is still valid.
     *
     * @return the booking, CONFIRMED if payment went through or FAILED if it did not
     * @throws HoldExpiredException if the seat hold ran out before confirmation
     */
    public Booking confirm(String bookingId, String userId) {
        Booking booking = findBooking(bookingId, userId);
        synchronized (booking) {
            if (booking.status() != BookingStatus.PENDING) {
                throw new InvalidBookingStateException(bookingId, booking.status(), BookingStatus.CONFIRMED);
            }
            boolean holdStillValid = booking.seatIds().stream()
                    .allMatch(seatId -> seatLockProvider.isLockedBy(booking.showId(), seatId, userId));
            if (!holdStillValid) {
                booking.moveTo(BookingStatus.EXPIRED);
                seatLockProvider.unlockSeats(booking.showId(), booking.seatIds(), userId);
                throw new HoldExpiredException(bookingId);
            }

            PaymentResult payment = paymentGateway.charge(bookingId, booking.amount());
            if (payment.successful()) {
                // Mark as booked before releasing the lock so no one can grab the seats in between.
                bookedSeats(booking.showId()).addAll(booking.seatIds());
                booking.confirm(payment.reference());
            } else {
                booking.moveTo(BookingStatus.FAILED);
            }
            seatLockProvider.unlockSeats(booking.showId(), booking.seatIds(), userId);
            return booking;
        }
    }

    public Booking cancel(String bookingId, String userId) {
        Booking booking = findBooking(bookingId, userId);
        synchronized (booking) {
            BookingStatus before = booking.status();
            booking.moveTo(BookingStatus.CANCELLED);
            if (before == BookingStatus.CONFIRMED) {
                bookedSeats(booking.showId()).removeAll(booking.seatIds());
            } else {
                seatLockProvider.unlockSeats(booking.showId(), booking.seatIds(), userId);
            }
            return booking;
        }
    }

    private Show findShow(String showId) {
        return showRepository.findById(showId).orElseThrow(() -> new NotFoundException("Show", showId));
    }

    private Booking findBooking(String bookingId, String userId) {
        return bookingRepository.findById(bookingId)
                .filter(booking -> booking.userId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Booking", bookingId));
    }

    private Set<String> bookedSeats(String showId) {
        return bookedSeatsByShow.computeIfAbsent(showId, id -> ConcurrentHashMap.newKeySet());
    }
}
