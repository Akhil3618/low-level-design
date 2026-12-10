package com.akhil.lld.parkinglot.pricing;

import com.akhil.lld.parkinglot.model.VehicleType;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

/**
 * Charges a per hour rate for each vehicle type. Every started hour is billed
 * and the minimum charge is one hour.
 */
public final class HourlyPricingStrategy implements PricingStrategy {

    private static final long SECONDS_PER_HOUR = 3600;

    private final Map<VehicleType, BigDecimal> hourlyRates = new EnumMap<>(VehicleType.class);

    public HourlyPricingStrategy(Map<VehicleType, BigDecimal> hourlyRates) {
        for (VehicleType type : VehicleType.values()) {
            BigDecimal rate = hourlyRates.get(type);
            if (rate == null || rate.signum() < 0) {
                throw new IllegalArgumentException("a non negative rate is required for " + type);
            }
            this.hourlyRates.put(type, rate);
        }
    }

    @Override
    public BigDecimal calculateFee(VehicleType vehicleType, Duration parkedFor) {
        long seconds = Math.max(0, parkedFor.toSeconds());
        long billableHours = Math.max(1, (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR);
        return hourlyRates.get(vehicleType).multiply(BigDecimal.valueOf(billableHours));
    }
}
