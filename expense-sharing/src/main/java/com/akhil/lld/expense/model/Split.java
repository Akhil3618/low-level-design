package com.akhil.lld.expense.model;

import java.math.BigDecimal;

/**
 * The share of one expense that a single user is responsible for.
 */
public record Split(User user, BigDecimal amount) {
}
