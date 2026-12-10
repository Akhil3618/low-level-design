package com.akhil.lld.expense.split;

import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Each participant owes a percentage of the total. Percentages must add up to 100.
 * Shares are rounded down to the paisa and any leftover paise go to the first
 * participants, so the shares always add up to the total.
 */
public final class PercentageSplit implements SplitStrategy {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final Map<User, BigDecimal> percentages;

    public PercentageSplit(Map<User, BigDecimal> percentages) {
        if (percentages.isEmpty()) {
            throw new InvalidSplitException("a percentage split needs at least one participant");
        }
        BigDecimal sum = percentages.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(HUNDRED) != 0) {
            throw new InvalidSplitException("percentages add up to " + sum + " instead of 100");
        }
        if (percentages.values().stream().anyMatch(p -> p.signum() < 0)) {
            throw new InvalidSplitException("percentages must not be negative");
        }
        this.percentages = new LinkedHashMap<>(percentages);
    }

    @Override
    public Set<User> participants() {
        return Set.copyOf(percentages.keySet());
    }

    @Override
    public List<Split> split(BigDecimal total) {
        long totalCents = Money.toCents(total);
        List<User> users = new ArrayList<>(percentages.keySet());
        long[] shares = new long[users.size()];
        long assigned = 0;
        for (int i = 0; i < users.size(); i++) {
            shares[i] = BigDecimal.valueOf(totalCents)
                    .multiply(percentages.get(users.get(i)))
                    .divide(HUNDRED, 0, RoundingMode.DOWN)
                    .longValueExact();
            assigned += shares[i];
        }
        long leftover = totalCents - assigned;
        for (int i = 0; leftover > 0; i = (i + 1) % shares.length, leftover--) {
            shares[i]++;
        }

        List<Split> splits = new ArrayList<>(users.size());
        for (int i = 0; i < users.size(); i++) {
            splits.add(new Split(users.get(i), Money.fromCents(shares[i])));
        }
        return splits;
    }
}
