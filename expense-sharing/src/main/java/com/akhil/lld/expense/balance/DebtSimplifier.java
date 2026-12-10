package com.akhil.lld.expense.balance;

import com.akhil.lld.expense.model.Transaction;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Turns net balances into a short list of payments.
 * <p>
 * Greedy approach: repeatedly match the person who is owed the most with the person
 * who owes the most and settle the smaller of the two amounts. Each step clears at
 * least one person, so n people need at most n - 1 payments. Finding the true minimum
 * is NP hard, and this greedy result is what most expense apps use in practice.
 */
public final class DebtSimplifier {

    private static final Comparator<Balance> LARGEST_FIRST =
            Comparator.comparing(Balance::amount).reversed()
                    .thenComparing(balance -> balance.user().id());

    public List<Transaction> simplify(Map<User, BigDecimal> netBalances) {
        BigDecimal total = netBalances.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() != 0) {
            throw new IllegalArgumentException("net balances must add up to zero but add up to " + total);
        }

        PriorityQueue<Balance> creditors = new PriorityQueue<>(LARGEST_FIRST);
        PriorityQueue<Balance> debtors = new PriorityQueue<>(LARGEST_FIRST);
        netBalances.forEach((user, amount) -> {
            if (amount.signum() > 0) {
                creditors.add(new Balance(user, amount));
            } else if (amount.signum() < 0) {
                debtors.add(new Balance(user, amount.negate()));
            }
        });

        List<Transaction> payments = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Balance creditor = creditors.poll();
            Balance debtor = debtors.poll();
            BigDecimal settled = creditor.amount().min(debtor.amount());
            payments.add(new Transaction(debtor.user(), creditor.user(), settled));

            BigDecimal creditLeft = creditor.amount().subtract(settled);
            BigDecimal debtLeft = debtor.amount().subtract(settled);
            if (creditLeft.signum() > 0) {
                creditors.add(new Balance(creditor.user(), creditLeft));
            }
            if (debtLeft.signum() > 0) {
                debtors.add(new Balance(debtor.user(), debtLeft));
            }
        }
        return payments;
    }

    private record Balance(User user, BigDecimal amount) {
    }
}
