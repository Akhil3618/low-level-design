package com.akhil.lld.cache;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheTest {

    @Test
    void lruEvictsTheLeastRecentlyUsedEntry() {
        Cache<Integer, String> cache = Cache.lru(2);
        cache.put(1, "one");
        cache.put(2, "two");

        cache.put(3, "three");

        assertFalse(cache.containsKey(1));
        assertTrue(cache.containsKey(2));
        assertTrue(cache.containsKey(3));
    }

    @Test
    void readingAnEntryMakesItRecentlyUsed() {
        Cache<Integer, String> cache = Cache.lru(2);
        cache.put(1, "one");
        cache.put(2, "two");

        cache.get(1);
        cache.put(3, "three");

        assertTrue(cache.containsKey(1));
        assertFalse(cache.containsKey(2));
    }

    @Test
    void updatingAKeyReplacesTheValueWithoutEvicting() {
        Cache<Integer, String> cache = Cache.lru(2);
        cache.put(1, "one");
        cache.put(2, "two");

        cache.put(1, "uno");
        cache.put(3, "three");

        assertEquals(Optional.of("uno"), cache.get(1));
        assertFalse(cache.containsKey(2));
        assertEquals(2, cache.size());
    }

    @Test
    void fifoIgnoresReads() {
        Cache<Integer, String> cache = Cache.fifo(2);
        cache.put(1, "one");
        cache.put(2, "two");

        cache.get(1);
        cache.put(3, "three");

        assertFalse(cache.containsKey(1));
        assertTrue(cache.containsKey(2));
    }

    @Test
    void removeFreesSpace() {
        Cache<Integer, String> cache = Cache.lru(2);
        cache.put(1, "one");
        cache.put(2, "two");

        assertTrue(cache.remove(1));
        cache.put(3, "three");

        assertTrue(cache.containsKey(2));
        assertTrue(cache.containsKey(3));
        assertFalse(cache.remove(99));
    }

    @Test
    void missingKeyReturnsEmpty() {
        assertEquals(Optional.empty(), Cache.lru(1).get("absent"));
    }

    @Test
    void capacityOfOneKeepsOnlyTheLatestEntry() {
        Cache<String, Integer> cache = Cache.lru(1);
        cache.put("a", 1);
        cache.put("b", 2);

        assertEquals(1, cache.size());
        assertEquals(Optional.of(2), cache.get("b"));
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> Cache.lru(0));
        assertThrows(NullPointerException.class, () -> Cache.lru(1).put(null, "x"));
    }

    @Test
    void sizeNeverExceedsCapacityUnderConcurrentWrites() throws Exception {
        Cache<Integer, Integer> cache = Cache.lru(50);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> writers = new ArrayList<>();
            for (int t = 0; t < 8; t++) {
                int offset = t * 1_000;
                writers.add(pool.submit(() -> {
                    for (int i = 0; i < 1_000; i++) {
                        cache.put(offset + i, i);
                        cache.get(offset + i / 2);
                    }
                }));
            }
            for (Future<?> writer : writers) {
                writer.get();
            }

            assertEquals(50, cache.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
