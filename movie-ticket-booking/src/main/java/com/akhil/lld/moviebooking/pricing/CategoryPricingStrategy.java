package com.akhil.lld.moviebooking.pricing;

import com.akhil.lld.moviebooking.model.Seat;
import com.akhil.lld.moviebooking.model.SeatCategory;
import com.akhil.lld.moviebooking.model.Show;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Base price per seat category, summed over the selected seats.
 */
public final class CategoryPricingStrategy implements PricingStrategy {

    private final Map<SeatCategory, BigDecimal> pricePerSeat = new EnumMap<>(SeatCategory.class);

    public CategoryPricingStrategy(Map<SeatCategory, BigDecimal> pricePerSeat) {
        for (SeatCategory category : SeatCategory.values()) {
            BigDecimal price = pricePerSeat.get(category);
            if (price == null || price.signum() < 0) {
                throw new IllegalArgumentException("a non negative price is required for " + category);
            }
            this.pricePerSeat.put(category, price);
        }
    }

    @Override
    public BigDecimal price(Show show, List<Seat> seats) {
        return seats.stream()
                .map(seat -> pricePerSeat.get(seat.category()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
