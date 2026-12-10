package com.akhil.lld.moviebooking.repository;

import com.akhil.lld.moviebooking.model.Booking;

import java.util.Optional;

public interface BookingRepository {

    Booking save(Booking booking);

    Optional<Booking> findById(String bookingId);
}
