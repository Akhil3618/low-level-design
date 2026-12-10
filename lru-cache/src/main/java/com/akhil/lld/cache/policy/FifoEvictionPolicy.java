package com.akhil.lld.cache.policy;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * First in, first out: reads do not change the order, the oldest insert is evicted.
 * Included to show that the cache works with any policy behind the same interface.
 */
public final class FifoEvictionPolicy<K> implements EvictionPolicy<K> {

    private final Set<K> insertionOrder = new LinkedHashSet<>();

    @Override
    public void keyAdded(K key) {
        insertionOrder.add(key);
    }

    @Override
    public void keyAccessed(K key) {
        // FIFO ignores reads on purpose.
    }

    @Override
    public void keyRemoved(K key) {
        insertionOrder.remove(key);
    }

    @Override
    public K evictKey() {
        Iterator<K> oldest = insertionOrder.iterator();
        if (!oldest.hasNext()) {
            throw new IllegalStateException("nothing to evict");
        }
        K key = oldest.next();
        oldest.remove();
        return key;
    }
}
