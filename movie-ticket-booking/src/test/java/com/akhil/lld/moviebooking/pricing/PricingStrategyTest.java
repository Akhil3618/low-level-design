package com.akhil.lld.moviebooking.pricing;

import com.akhil.lld.moviebooking.model.Movie;
import com.akhil.lld.moviebooking.model.Screen;
import com.akhil.lld.moviebooking.model.Seat;
import com.akhil.lld.moviebooking.model.SeatCategory;
import com.akhil.lld.moviebooking.model.Show;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingStrategyTest {

    private final PricingStrategy byCategory = new CategoryPricingStrategy(Map.of(
            SeatCategory.REGULAR, new BigDecimal("200"),
            SeatCategory.PREMIUM, new BigDecimal("300"),
            SeatCategory.RECLINER, new BigDecimal("500")));

    private final List<Seat> seats = List.of(
            new Seat("A1", SeatCategory.REGULAR),
            new Seat("C1", SeatCategory.RECLINER));

    @Test
    void categoryPricingAddsUpSeatPrices() {
        assertEquals(0, new BigDecimal("700").compareTo(byCategory.price(showOn(2026, 1, 7), seats)));
    }

    @Test
    void weekendSurchargeOnlyAppliesOnSaturdayAndSunday() {
        PricingStrategy pricing = new WeekendSurchargePricing(byCategory, new BigDecimal("10"));

        // 7 Jan 2026 is a Wednesday, 10 Jan 2026 is a Saturday.
        assertEquals(0, new BigDecimal("700").compareTo(pricing.price(showOn(2026, 1, 7), seats)));
        assertEquals(0, new BigDecimal("770").compareTo(pricing.price(showOn(2026, 1, 10), seats)));
    }

    private static Show showOn(int year, int month, int day) {
        return new Show("SH", new Movie("M", "Movie", 100), new Screen("S", "Audi", List.of()),
                LocalDateTime.of(year, month, day, 18, 0));
    }
}
