package com.akhil.lld.moviebooking.pricing;

import com.akhil.lld.moviebooking.model.Seat;
import com.akhil.lld.moviebooking.model.Show;

import java.math.BigDecimal;
import java.util.List;

public interface PricingStrategy {

    BigDecimal price(Show show, List<Seat> seats);
}
