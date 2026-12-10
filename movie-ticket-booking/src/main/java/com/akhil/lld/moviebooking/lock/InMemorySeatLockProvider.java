package com.akhil.lld.moviebooking.lock;

import com.akhil.lld.moviebooking.exception.SeatUnavailableException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Seat locks kept in memory with a fixed time to live.
 * <p>
 * Locks are grouped per show and each show's map is guarded by its own monitor, so
 * holds on different shows never wait for each other. Expired locks are treated as
 * absent and are overwritten lazily, which avoids a background cleanup thread.
 */
public final class InMemorySeatLockProvider implements SeatLockProvider {

    private final Duration holdDuration;
    private final Clock clock;
    private final Map<String, Map<String, SeatLock>> locksByShow = new ConcurrentHashMap<>();

    public InMemorySeatLockProvider(Duration holdDuration, Clock clock) {
        if (holdDuration.isNegative() || holdDuration.isZero()) {
            throw new IllegalArgumentException("holdDuration must be positive");
        }
        this.holdDuration = holdDuration;
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void lockSeats(String showId, Collection<String> seatIds, String userId) {
        Map<String, SeatLock> showLocks = showLocks(showId);
        synchronized (showLocks) {
            Instant now = clock.instant();
            for (String seatId : seatIds) {
                SeatLock existing = showLocks.get(seatId);
                if (existing != null && existing.isActiveAt(now)) {
                    throw new SeatUnavailableException(showId, seatId);
                }
            }
            Instant expiresAt = now.plus(holdDuration);
            for (String seatId : seatIds) {
                showLocks.put(seatId, new SeatLock(seatId, userId, expiresAt));
            }
        }
    }

    @Override
    public boolean isLockedBy(String showId, String seatId, String userId) {
        Map<String, SeatLock> showLocks = showLocks(showId);
        synchronized (showLocks) {
            SeatLock lock = showLocks.get(seatId);
            return lock != null && lock.userId().equals(userId) && lock.isActiveAt(clock.instant());
        }
    }

    @Override
    public void unlockSeats(String showId, Collection<String> seatIds, String userId) {
        Map<String, SeatLock> showLocks = showLocks(showId);
        synchronized (showLocks) {
            for (String seatId : seatIds) {
                SeatLock lock = showLocks.get(seatId);
                if (lock != null && lock.userId().equals(userId)) {
                    showLocks.remove(seatId);
                }
            }
        }
    }

    @Override
    public Set<String> lockedSeatIds(String showId) {
        Map<String, SeatLock> showLocks = showLocks(showId);
        synchronized (showLocks) {
            Instant now = clock.instant();
            return showLocks.values().stream()
                    .filter(lock -> lock.isActiveAt(now))
                    .map(SeatLock::seatId)
                    .collect(Collectors.toUnmodifiableSet());
        }
    }

    private Map<String, SeatLock> showLocks(String showId) {
        return locksByShow.computeIfAbsent(showId, id -> new HashMap<>());
    }

    private record SeatLock(String seatId, String userId, Instant expiresAt) {

        boolean isActiveAt(Instant now) {
            return now.isBefore(expiresAt);
        }
    }
}
