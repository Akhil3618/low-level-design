package com.akhil.lld.expense;

import com.akhil.lld.expense.balance.DebtSimplifier;
import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.User;
import com.akhil.lld.expense.split.EqualSplit;
import com.akhil.lld.expense.split.ExactSplit;
import com.akhil.lld.expense.split.PercentageSplit;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Console walkthrough of a weekend trip. Run with {@code ./mvnw -pl expense-sharing compile exec:java}.
 */
public final class ExpenseSharingDemo {

    public static void main(String[] args) {
        User aman = new User("u1", "Aman");
        User riya = new User("u2", "Riya");
        User kabir = new User("u3", "Kabir");

        ExpenseService service = new ExpenseService(new DebtSimplifier(), Clock.systemDefaultZone());
        service.addListener(new ExpenseListener() {
            @Override
            public void onExpenseAdded(Group group, Expense expense) {
                System.out.println("[" + group.name() + "] " + expense.paidBy() + " added '"
                        + expense.description() + "' for " + expense.amount());
            }
        });

        Group trip = service.createGroup("Rishikesh trip", List.of(aman, riya, kabir));

        service.addExpense(trip.id(), "Hotel", aman, Money.of("4500"), new EqualSplit(List.of(aman, riya, kabir)));

        Map<User, BigDecimal> cab = new LinkedHashMap<>();
        cab.put(riya, Money.of("700"));
        cab.put(kabir, Money.of("500"));
        service.addExpense(trip.id(), "Cab", riya, Money.of("1200"), new ExactSplit(cab));

        Map<User, BigDecimal> rafting = new LinkedHashMap<>();
        rafting.put(aman, new BigDecimal("20"));
        rafting.put(riya, new BigDecimal("40"));
        rafting.put(kabir, new BigDecimal("40"));
        service.addExpense(trip.id(), "Rafting", kabir, Money.of("3000"), new PercentageSplit(rafting));

        System.out.println();
        System.out.println("Pairwise debts:");
        service.outstandingDebts(trip.id()).forEach(debt -> System.out.println("  " + debt));

        System.out.println("Simplified payments:");
        service.simplifiedDebts(trip.id()).forEach(payment -> System.out.println("  " + payment));
    }

    private ExpenseSharingDemo() {
    }
}
