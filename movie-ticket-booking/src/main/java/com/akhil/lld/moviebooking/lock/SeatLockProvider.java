package com.akhil.lld.moviebooking.lock;

import java.util.Collection;
import java.util.Set;

/**
 * Temporarily reserves seats while a user pays.
 * <p>
 * The booking service only knows this interface. The in memory version is enough for a
 * single process; a deployment with several app instances could put a Redis based
 * implementation behind the same interface without touching the service.
 */
public interface SeatLockProvider {

    /**
     * Locks every seat or none of them.
     *
     * @throws com.akhil.lld.moviebooking.exception.SeatUnavailableException if any seat is already locked
     */
    void lockSeats(String showId, Collection<String> seatIds, String userId);

    boolean isLockedBy(String showId, String seatId, String userId);

    /**
     * Removes the user's locks on these seats. Locks held by other users are left alone.
     */
    void unlockSeats(String showId, Collection<String> seatIds, String userId);

    Set<String> lockedSeatIds(String showId);
}
