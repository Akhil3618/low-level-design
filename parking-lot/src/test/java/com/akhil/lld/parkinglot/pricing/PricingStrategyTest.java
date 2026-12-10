package com.akhil.lld.parkinglot.pricing;

import com.akhil.lld.parkinglot.model.VehicleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingStrategyTest {

    private final HourlyPricingStrategy hourly = new HourlyPricingStrategy(Map.of(
            VehicleType.MOTORCYCLE, new BigDecimal("10"),
            VehicleType.CAR, new BigDecimal("20"),
            VehicleType.TRUCK, new BigDecimal("50")));

    @ParameterizedTest(name = "{0} minutes for a {1} costs {2}")
    @CsvSource({
            "0,   CAR,        20",
            "1,   CAR,        20",
            "60,  CAR,        20",
            "61,  CAR,        40",
            "180, TRUCK,      150",
            "245, MOTORCYCLE, 50"
    })
    void hourlyPricingBillsEveryStartedHour(long minutes, VehicleType type, String expectedFee) {
        BigDecimal fee = hourly.calculateFee(type, Duration.ofMinutes(minutes));

        assertEquals(0, new BigDecimal(expectedFee).compareTo(fee));
    }

    @Test
    void hourlyPricingNeedsARateForEveryVehicleType() {
        assertThrows(IllegalArgumentException.class,
                () -> new HourlyPricingStrategy(Map.of(VehicleType.CAR, BigDecimal.TEN)));
    }

    @Test
    void gracePeriodMakesShortStaysFree() {
        PricingStrategy pricing = new GracePeriodPricing(hourly, Duration.ofMinutes(15));

        assertEquals(0, BigDecimal.ZERO.compareTo(pricing.calculateFee(VehicleType.CAR, Duration.ofMinutes(15))));
        assertEquals(0, new BigDecimal("20").compareTo(pricing.calculateFee(VehicleType.CAR, Duration.ofMinutes(16))));
    }
}
