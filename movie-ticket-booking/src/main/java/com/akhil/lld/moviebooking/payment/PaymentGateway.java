package com.akhil.lld.moviebooking.payment;

import java.math.BigDecimal;

/**
 * Port to whatever payment provider is used. A real integration would be an adapter
 * that implements this interface and translates to the provider's SDK.
 */
@FunctionalInterface
public interface PaymentGateway {

    PaymentResult charge(String bookingId, BigDecimal amount);
}
