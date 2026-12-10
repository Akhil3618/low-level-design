package com.akhil.lld.parkinglot.pricing;

import com.akhil.lld.parkinglot.model.VehicleType;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Strategy for turning a parking duration into a fee.
 */
public interface PricingStrategy {

    BigDecimal calculateFee(VehicleType vehicleType, Duration parkedFor);
}
