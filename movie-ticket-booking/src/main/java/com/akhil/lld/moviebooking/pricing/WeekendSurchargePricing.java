package com.akhil.lld.moviebooking.pricing;

import com.akhil.lld.moviebooking.model.Seat;
import com.akhil.lld.moviebooking.model.Show;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Objects;

/**
 * Decorator that adds a percentage on Saturday and Sunday shows on top of any other pricing.
 */
public final class WeekendSurchargePricing implements PricingStrategy {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final PricingStrategy delegate;
    private final BigDecimal surchargePercent;

    public WeekendSurchargePricing(PricingStrategy delegate, BigDecimal surchargePercent) {
        this.delegate = Objects.requireNonNull(delegate);
        if (surchargePercent.signum() < 0) {
            throw new IllegalArgumentException("surchargePercent must not be negative");
        }
        this.surchargePercent = surchargePercent;
    }

    @Override
    public BigDecimal price(Show show, List<Seat> seats) {
        BigDecimal base = delegate.price(show, seats);
        DayOfWeek day = show.startTime().getDayOfWeek();
        if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
            return base;
        }
        BigDecimal surcharge = base.multiply(surchargePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return base.add(surcharge);
    }
}
