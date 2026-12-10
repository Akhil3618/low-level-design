package com.akhil.lld.moviebooking.model;

import java.time.LocalDateTime;

/**
 * One screening of a movie on a screen at a given local time.
 */
public record Show(String id, Movie movie, Screen screen, LocalDateTime startTime) {
}
