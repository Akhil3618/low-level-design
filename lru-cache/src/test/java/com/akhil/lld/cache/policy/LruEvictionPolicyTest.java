package com.akhil.lld.cache.policy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LruEvictionPolicyTest {

    @Test
    void evictsInLeastRecentlyUsedOrder() {
        LruEvictionPolicy<String> policy = new LruEvictionPolicy<>();
        policy.keyAdded("a");
        policy.keyAdded("b");
        policy.keyAdded("c");
        policy.keyAccessed("a");

        assertEquals("b", policy.evictKey());
        assertEquals("c", policy.evictKey());
        assertEquals("a", policy.evictKey());
    }

    @Test
    void removedKeysAreNotEvictedLater() {
        LruEvictionPolicy<String> policy = new LruEvictionPolicy<>();
        policy.keyAdded("a");
        policy.keyAdded("b");
        policy.keyRemoved("a");

        assertEquals("b", policy.evictKey());
        assertThrows(IllegalStateException.class, policy::evictKey);
    }
}
