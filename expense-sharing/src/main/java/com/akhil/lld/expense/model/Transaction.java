package com.akhil.lld.expense.model;

import java.math.BigDecimal;

/**
 * "from pays to this amount". Used both for recorded settlements and for suggested payments.
 */
public record Transaction(User from, User to, BigDecimal amount) {

    @Override
    public String toString() {
        return from + " pays " + to + " " + amount;
    }
}
