package com.akhil.lld.expense.split;

import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Each participant owes a fixed amount. The amounts must add up to the total.
 */
public final class ExactSplit implements SplitStrategy {

    private final Map<User, BigDecimal> amounts;

    public ExactSplit(Map<User, BigDecimal> amounts) {
        if (amounts.isEmpty()) {
            throw new InvalidSplitException("an exact split needs at least one participant");
        }
        this.amounts = new LinkedHashMap<>();
        amounts.forEach((user, amount) -> {
            if (amount.signum() < 0) {
                throw new InvalidSplitException("share of " + user + " must not be negative");
            }
            this.amounts.put(user, Money.normalize(amount));
        });
    }

    @Override
    public Set<User> participants() {
        return Set.copyOf(amounts.keySet());
    }

    @Override
    public List<Split> split(BigDecimal total) {
        BigDecimal sum = amounts.values().stream().reduce(Money.ZERO, BigDecimal::add);
        if (sum.compareTo(total) != 0) {
            throw new InvalidSplitException("shares add up to " + sum + " but the expense is " + total);
        }
        return amounts.entrySet().stream()
                .map(entry -> new Split(entry.getKey(), entry.getValue()))
                .toList();
    }
}
