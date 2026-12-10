# LRU cache

A fixed size in memory cache that drops the least recently used entry when it is full, built by hand with a hash map and a doubly linked list.

## Requirements

1. `get(key)` and `put(key, value)` both run in O(1) time.
2. The cache has a fixed capacity. When a new key is added to a full cache, one existing entry is evicted.
3. With the LRU policy, the evicted entry is the one that was read or written longest ago. Reading an entry makes it the most recently used.
4. Putting an existing key replaces its value and counts as a use. It does not evict anything.
5. The eviction rule is pluggable. A FIFO policy is included to show this.
6. The cache is safe to use from several threads.

## Class diagram

```mermaid
classDiagram
    class Cache~K, V~ {
        -int capacity
        -Map~K, V~ store
        -EvictionPolicy~K~ evictionPolicy
        +lru(int capacity)$ Cache
        +fifo(int capacity)$ Cache
        +get(K) Optional~V~
        +put(K, V)
        +remove(K) boolean
        +size() int
    }
    class EvictionPolicy~K~ {
        <<interface>>
        +keyAdded(K)
        +keyAccessed(K)
        +keyRemoved(K)
        +evictKey() K
    }
    class LruEvictionPolicy~K~ {
        -DoublyLinkedList~K~ order
        -Map~K, Node~ nodes
    }
    class FifoEvictionPolicy~K~ {
        -LinkedHashSet~K~ insertionOrder
    }
    class DoublyLinkedList~E~ {
        -Node head
        -Node tail
        +addLast(E) Node
        +moveToLast(Node)
        +remove(Node)
        +first() Node
    }

    Cache --> EvictionPolicy
    EvictionPolicy <|.. LruEvictionPolicy
    EvictionPolicy <|.. FifoEvictionPolicy
    LruEvictionPolicy *-- DoublyLinkedList
```

## How LRU works here

```
HashMap: key -> node              Doubly linked list (oldest on the left)
  "110001" -> n1                  head <-> n2 <-> n3 <-> n1 <-> tail
  "122001" -> n2                          ^                ^
  "201301" -> n3                     evict this      most recently used
```

- **get / put of an existing key**: look up the node in the map, unlink it and move it to the end. O(1).
- **put of a new key when full**: remove the first real node after `head` (the least recently used), delete it from the map, then add the new node at the end. O(1).
- The `head` and `tail` sentinel nodes mean the code never has to check for null neighbours.

## Design patterns

| Pattern | Where | Why |
|---|---|---|
| Strategy | `EvictionPolicy` with `LruEvictionPolicy` and `FifoEvictionPolicy` | `Cache` handles storage and capacity, the policy decides what to evict. A new policy (LFU, for example) is a new class. |
| Static factory methods | `Cache.lru(capacity)`, `Cache.fifo(capacity)` | Readable creation without exposing which policy class is used. |

## Notes

- Thread safety comes from `synchronized` methods on `Cache`. An LRU read also changes the order, so a read write lock would not help much here. A single lock keeps it simple and correct.
- In production Java code, `LinkedHashMap` with `accessOrder = true` and `removeEldestEntry` gives an LRU cache in a few lines, and libraries such as Caffeine do this at scale. This module builds the structure by hand because that is what the interview question asks for.

## Run

```bash
./mvnw -pl lru-cache test
./mvnw -pl lru-cache compile exec:java
```
