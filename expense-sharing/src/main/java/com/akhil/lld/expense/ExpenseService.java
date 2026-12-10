package com.akhil.lld.expense;

import com.akhil.lld.expense.balance.DebtSimplifier;
import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.Transaction;
import com.akhil.lld.expense.model.User;
import com.akhil.lld.expense.split.SplitStrategy;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Entry point for clients. Validates input, updates the group and notifies listeners.
 * Each group is locked while it changes, so two people adding expenses to the same
 * group at once cannot corrupt its balances.
 */
public final class ExpenseService {

    private final Map<String, Group> groups = new ConcurrentHashMap<>();
    private final List<ExpenseListener> listeners = new CopyOnWriteArrayList<>();
    private final DebtSimplifier debtSimplifier;
    private final Clock clock;
    private final AtomicLong groupSequence = new AtomicLong();
    private final AtomicLong expenseSequence = new AtomicLong();

    public ExpenseService(DebtSimplifier debtSimplifier, Clock clock) {
        this.debtSimplifier = Objects.requireNonNull(debtSimplifier);
        this.clock = Objects.requireNonNull(clock);
    }

    public void addListener(ExpenseListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public Group createGroup(String name, Collection<User> members) {
        Group group = new Group("G" + groupSequence.incrementAndGet(), name);
        members.forEach(group::addMember);
        groups.put(group.id(), group);
        return group;
    }

    public void addMember(String groupId, User user) {
        Group group = group(groupId);
        synchronized (group) {
            group.addMember(user);
        }
    }

    public Expense addExpense(String groupId, String description, User paidBy,
                              BigDecimal amount, SplitStrategy splitStrategy) {
        BigDecimal total = Money.requirePositive(amount);
        Group group = group(groupId);
        Expense expense;
        synchronized (group) {
            requireMember(group, paidBy);
            splitStrategy.participants().forEach(user -> requireMember(group, user));
            List<Split> splits = splitStrategy.split(total);
            expense = new Expense("E" + expenseSequence.incrementAndGet(), description, paidBy,
                    total, splits, clock.instant());
            group.addExpense(expense);
        }
        listeners.forEach(listener -> listener.onExpenseAdded(group, expense));
        return expense;
    }

    public Transaction settleUp(String groupId, User from, User to, BigDecimal amount) {
        BigDecimal paid = Money.requirePositive(amount);
        Group group = group(groupId);
        Transaction payment = new Transaction(from, to, paid);
        synchronized (group) {
            requireMember(group, from);
            requireMember(group, to);
            group.balanceSheet().recordPayment(from, to, paid);
        }
        listeners.forEach(listener -> listener.onSettlement(group, payment));
        return payment;
    }

    public BigDecimal amountOwed(String groupId, User debtor, User creditor) {
        Group group = group(groupId);
        synchronized (group) {
            return group.balanceSheet().amountOwed(debtor, creditor);
        }
    }

    public Map<User, BigDecimal> netBalances(String groupId) {
        Group group = group(groupId);
        synchronized (group) {
            return group.balanceSheet().netBalances();
        }
    }

    public List<Transaction> outstandingDebts(String groupId) {
        Group group = group(groupId);
        synchronized (group) {
            return group.balanceSheet().outstandingDebts();
        }
    }

    /**
     * Suggested payments that clear every balance in the group with as few transfers as the greedy approach finds.
     */
    public List<Transaction> simplifiedDebts(String groupId) {
        return debtSimplifier.simplify(netBalances(groupId));
    }

    private Group group(String groupId) {
        Group group = groups.get(groupId);
        if (group == null) {
            throw new GroupNotFoundException(groupId);
        }
        return group;
    }

    private static void requireMember(Group group, User user) {
        if (!group.isMember(user)) {
            throw new NotAGroupMemberException(user, group);
        }
    }
}
