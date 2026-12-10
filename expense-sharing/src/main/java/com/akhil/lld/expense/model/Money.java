package com.akhil.lld.expense.model;

import java.math.BigDecimal;

/**
 * Helpers for money amounts. Internally amounts are split in whole paise (cents)
 * so that the shares of an expense always add up to the exact total.
 */
public final class Money {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    public static BigDecimal of(String amount) {
        return normalize(new BigDecimal(amount));
    }

    /**
     * Returns the amount with exactly two decimal places.
     *
     * @throws IllegalArgumentException if the amount has fractions of a paisa
     */
    public static BigDecimal normalize(BigDecimal amount) {
        return fromCents(toCents(amount));
    }

    public static long toCents(BigDecimal amount) {
        try {
            return amount.movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("amount must have at most two decimal places: " + amount, e);
        }
    }

    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }

    public static BigDecimal requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
        return normalize(amount);
    }

    private Money() {
    }
}
