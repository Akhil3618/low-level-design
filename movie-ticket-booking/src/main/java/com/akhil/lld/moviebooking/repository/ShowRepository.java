package com.akhil.lld.moviebooking.repository;

import com.akhil.lld.moviebooking.model.Show;

import java.util.List;
import java.util.Optional;

public interface ShowRepository {

    Show save(Show show);

    Optional<Show> findById(String showId);

    List<Show> findByMovieId(String movieId);
}
