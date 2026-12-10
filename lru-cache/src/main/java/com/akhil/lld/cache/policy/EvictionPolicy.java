package com.akhil.lld.cache.policy;

/**
 * Strategy that decides which key leaves the cache when it is full.
 * The cache tells the policy about every add, read and removal so it can keep its own ordering.
 */
public interface EvictionPolicy<K> {

    void keyAdded(K key);

    void keyAccessed(K key);

    void keyRemoved(K key);

    /**
     * Picks the key to evict and stops tracking it.
     *
     * @throws IllegalStateException if no key is tracked
     */
    K evictKey();
}
