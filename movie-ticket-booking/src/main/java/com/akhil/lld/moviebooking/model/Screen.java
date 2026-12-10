package com.akhil.lld.moviebooking.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * An auditorium with a fixed seat layout.
 */
public final class Screen {

    private final String id;
    private final String name;
    private final Map<String, Seat> seatsById = new LinkedHashMap<>();

    public Screen(String id, String name, List<Seat> seats) {
        this.id = id;
        this.name = name;
        for (Seat seat : seats) {
            if (seatsById.put(seat.id(), seat) != null) {
                throw new IllegalArgumentException("duplicate seat " + seat.id());
            }
        }
    }

    /**
     * Builds a simple layout: each row letter gets {@code seatsPerRow} seats of the given category.
     */
    public static Screen withRows(String id, String name, int seatsPerRow, Map<Character, SeatCategory> rows) {
        List<Seat> seats = rows.entrySet().stream()
                .flatMap(row -> IntStream.rangeClosed(1, seatsPerRow)
                        .mapToObj(number -> new Seat(row.getKey() + String.valueOf(number), row.getValue())))
                .toList();
        return new Screen(id, name, seats);
    }

    public Optional<Seat> seat(String seatId) {
        return Optional.ofNullable(seatsById.get(seatId));
    }

    public List<Seat> seats() {
        return List.copyOf(seatsById.values());
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }
}
