package com.akhil.lld.cache;

/**
 * Console walkthrough. Run with {@code ./mvnw -pl lru-cache compile exec:java}.
 */
public final class CacheDemo {

    public static void main(String[] args) {
        Cache<String, String> cityByPin = Cache.lru(3);
        cityByPin.put("110001", "New Delhi");
        cityByPin.put("122001", "Gurugram");
        cityByPin.put("201301", "Noida");

        cityByPin.get("110001"); // New Delhi is now the most recently used
        cityByPin.put("121001", "Faridabad"); // cache is full, so the least recently used entry goes

        System.out.println("Gurugram still cached? " + cityByPin.containsKey("122001"));
        System.out.println("New Delhi still cached? " + cityByPin.containsKey("110001"));
        System.out.println("Size: " + cityByPin.size() + " of " + cityByPin.capacity());
    }

    private CacheDemo() {
    }
}
