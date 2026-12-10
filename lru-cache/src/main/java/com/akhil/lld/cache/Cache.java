package com.akhil.lld.cache;

import com.akhil.lld.cache.policy.EvictionPolicy;
import com.akhil.lld.cache.policy.FifoEvictionPolicy;
import com.akhil.lld.cache.policy.LruEvictionPolicy;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Fixed size key value cache. Storage is a plain HashMap; which entry to drop when the
 * cache is full is delegated to an {@link EvictionPolicy}. Methods are synchronized,
 * which is simple and correct for moderate traffic.
 */
public final class Cache<K, V> {

    private final int capacity;
    private final Map<K, V> store;
    private final EvictionPolicy<K> evictionPolicy;

    public Cache(int capacity, EvictionPolicy<K> evictionPolicy) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
        this.store = new HashMap<>();
        this.evictionPolicy = Objects.requireNonNull(evictionPolicy);
    }

    public static <K, V> Cache<K, V> lru(int capacity) {
        return new Cache<>(capacity, new LruEvictionPolicy<>());
    }

    public static <K, V> Cache<K, V> fifo(int capacity) {
        return new Cache<>(capacity, new FifoEvictionPolicy<>());
    }

    public synchronized Optional<V> get(K key) {
        Objects.requireNonNull(key, "key must not be null");
        if (!store.containsKey(key)) {
            return Optional.empty();
        }
        evictionPolicy.keyAccessed(key);
        return Optional.of(store.get(key));
    }

    /**
     * Adds or replaces a value. If the key is new and the cache is full, one entry is evicted first.
     */
    public synchronized void put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        if (store.containsKey(key)) {
            store.put(key, value);
            evictionPolicy.keyAccessed(key);
            return;
        }
        if (store.size() == capacity) {
            K evicted = evictionPolicy.evictKey();
            store.remove(evicted);
        }
        store.put(key, value);
        evictionPolicy.keyAdded(key);
    }

    public synchronized boolean remove(K key) {
        if (store.remove(key) == null) {
            return false;
        }
        evictionPolicy.keyRemoved(key);
        return true;
    }

    public synchronized boolean containsKey(K key) {
        return store.containsKey(key);
    }

    public synchronized int size() {
        return store.size();
    }

    public int capacity() {
        return capacity;
    }
}
