package com.akhil.lld.cache.policy;

import java.util.HashMap;
import java.util.Map;

/**
 * Least recently used: the list runs from oldest access (front) to newest (back).
 * The map gives O(1) access to a key's node so it can be moved to the back on every read.
 */
public final class LruEvictionPolicy<K> implements EvictionPolicy<K> {

    private final DoublyLinkedList<K> order = new DoublyLinkedList<>();
    private final Map<K, DoublyLinkedList.Node<K>> nodes = new HashMap<>();

    @Override
    public void keyAdded(K key) {
        if (nodes.containsKey(key)) {
            keyAccessed(key);
            return;
        }
        nodes.put(key, order.addLast(key));
    }

    @Override
    public void keyAccessed(K key) {
        DoublyLinkedList.Node<K> node = nodes.get(key);
        if (node != null) {
            order.moveToLast(node);
        }
    }

    @Override
    public void keyRemoved(K key) {
        DoublyLinkedList.Node<K> node = nodes.remove(key);
        if (node != null) {
            order.remove(node);
        }
    }

    @Override
    public K evictKey() {
        DoublyLinkedList.Node<K> oldest = order.first();
        if (oldest == null) {
            throw new IllegalStateException("nothing to evict");
        }
        keyRemoved(oldest.value());
        return oldest.value();
    }
}
