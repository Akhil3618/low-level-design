package com.akhil.lld.parkinglot.pricing;

import com.akhil.lld.parkinglot.model.VehicleType;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Decorator that makes short stays free and otherwise defers to the wrapped strategy.
 * Any pricing strategy can get a grace period without changing its code.
 */
public final class GracePeriodPricing implements PricingStrategy {

    private final PricingStrategy delegate;
    private final Duration gracePeriod;

    public GracePeriodPricing(PricingStrategy delegate, Duration gracePeriod) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        if (gracePeriod.isNegative()) {
            throw new IllegalArgumentException("gracePeriod must not be negative");
        }
        this.gracePeriod = gracePeriod;
    }

    @Override
    public BigDecimal calculateFee(VehicleType vehicleType, Duration parkedFor) {
        if (parkedFor.compareTo(gracePeriod) <= 0) {
            return BigDecimal.ZERO;
        }
        return delegate.calculateFee(vehicleType, parkedFor);
    }
}
