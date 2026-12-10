package com.akhil.lld.parkinglot.model;

/**
 * Physical size of a parking spot, ordered from smallest to largest.
 */
public enum SpotSize {
    SMALL,
    MEDIUM,
    LARGE;

    /**
     * A spot can hold any vehicle that needs the same size or a smaller one.
     */
    public boolean canFit(SpotSize required) {
        return this.compareTo(required) >= 0;
    }
}
