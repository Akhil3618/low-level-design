package com.akhil.lld.moviebooking.repository;

import com.akhil.lld.moviebooking.model.Show;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryShowRepository implements ShowRepository {

    private final Map<String, Show> shows = new ConcurrentHashMap<>();

    @Override
    public Show save(Show show) {
        shows.put(show.id(), show);
        return show;
    }

    @Override
    public Optional<Show> findById(String showId) {
        return Optional.ofNullable(shows.get(showId));
    }

    @Override
    public List<Show> findByMovieId(String movieId) {
        return shows.values().stream()
                .filter(show -> show.movie().id().equals(movieId))
                .sorted(Comparator.comparing(Show::startTime))
                .toList();
    }
}
