package com.akhil.lld.expense.balance;

import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.Transaction;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pairwise balances between users.
 * <p>
 * {@code balances[a][b] > 0} means b owes a that much, and the table is kept
 * symmetric ({@code balances[b][a]} holds the negated value). Debts in opposite
 * directions cancel out automatically.
 */
public final class BalanceSheet {

    private final Map<User, Map<User, BigDecimal>> balances = new LinkedHashMap<>();

    public void recordExpense(Expense expense) {
        for (Split split : expense.splits()) {
            if (!split.user().equals(expense.paidBy()) && split.amount().signum() > 0) {
                addDebt(split.user(), expense.paidBy(), split.amount());
            }
        }
    }

    /**
     * Records that {@code from} paid {@code to} to settle a debt.
     *
     * @throws IllegalArgumentException if the payment is larger than what is owed
     */
    public void recordPayment(User from, User to, BigDecimal amount) {
        BigDecimal owed = amountOwed(from, to);
        if (amount.compareTo(owed) > 0) {
            throw new IllegalArgumentException(from + " owes " + to + " only " + owed);
        }
        addDebt(to, from, amount);
    }

    public BigDecimal amountOwed(User debtor, User creditor) {
        BigDecimal value = balances.getOrDefault(creditor, Map.of()).getOrDefault(debtor, Money.ZERO);
        return value.signum() > 0 ? value : Money.ZERO;
    }

    /**
     * Positive when the group owes this user money, negative when the user owes the group.
     */
    public BigDecimal netBalance(User user) {
        return balances.getOrDefault(user, Map.of()).values().stream()
                .reduce(Money.ZERO, BigDecimal::add);
    }

    public Map<User, BigDecimal> netBalances() {
        Map<User, BigDecimal> result = new LinkedHashMap<>();
        balances.keySet().forEach(user -> result.put(user, netBalance(user)));
        return result;
    }

    /**
     * Every pairwise debt that is still open, before any simplification.
     */
    public List<Transaction> outstandingDebts() {
        List<Transaction> debts = new ArrayList<>();
        balances.forEach((creditor, row) -> row.forEach((debtor, amount) -> {
            if (amount.signum() > 0) {
                debts.add(new Transaction(debtor, creditor, amount));
            }
        }));
        return debts;
    }

    private void addDebt(User debtor, User creditor, BigDecimal amount) {
        balances.computeIfAbsent(creditor, key -> new LinkedHashMap<>()).merge(debtor, amount, BigDecimal::add);
        balances.computeIfAbsent(debtor, key -> new LinkedHashMap<>()).merge(creditor, amount.negate(), BigDecimal::add);
    }
}
