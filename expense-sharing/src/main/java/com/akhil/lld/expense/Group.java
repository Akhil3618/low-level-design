package com.akhil.lld.expense;

import com.akhil.lld.expense.balance.BalanceSheet;
import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.User;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A set of people who share expenses, for example flatmates or a trip.
 * Only {@link ExpenseService} changes a group, which is why the mutators are package private.
 */
public final class Group {

    private final String id;
    private final String name;
    private final Set<User> members = new LinkedHashSet<>();
    private final List<Expense> expenses = new ArrayList<>();
    private final BalanceSheet balanceSheet = new BalanceSheet();

    Group(String id, String name) {
        this.id = id;
        this.name = name;
    }

    void addMember(User user) {
        members.add(user);
    }

    void addExpense(Expense expense) {
        expenses.add(expense);
        balanceSheet.recordExpense(expense);
    }

    BalanceSheet balanceSheet() {
        return balanceSheet;
    }

    public boolean isMember(User user) {
        return members.contains(user);
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Set<User> members() {
        return Set.copyOf(members);
    }

    public List<Expense> expenses() {
        return List.copyOf(expenses);
    }
}
