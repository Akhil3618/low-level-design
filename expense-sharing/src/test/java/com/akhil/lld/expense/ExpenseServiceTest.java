package com.akhil.lld.expense;

import com.akhil.lld.expense.balance.DebtSimplifier;
import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Transaction;
import com.akhil.lld.expense.model.User;
import com.akhil.lld.expense.split.EqualSplit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseServiceTest {

    private final User aman = new User("u1", "Aman");
    private final User riya = new User("u2", "Riya");
    private final User kabir = new User("u3", "Kabir");
    private final User outsider = new User("u9", "Neha");

    private ExpenseService service;
    private String flat;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
        service = new ExpenseService(new DebtSimplifier(), clock);
        flat = service.createGroup("Flat 302", List.of(aman, riya, kabir)).id();
    }

    @Test
    void equalExpenseMakesOthersOweThePayer() {
        service.addExpense(flat, "Groceries", aman, Money.of("900"), new EqualSplit(List.of(aman, riya, kabir)));

        assertEquals(Money.of("300"), service.amountOwed(flat, riya, aman));
        assertEquals(Money.of("300"), service.amountOwed(flat, kabir, aman));
        assertEquals(Money.of("600"), service.netBalances(flat).get(aman));
        assertEquals(Money.of("-300"), service.netBalances(flat).get(riya));
    }

    @Test
    void debtsInOppositeDirectionsCancelOut() {
        service.addExpense(flat, "Electricity", aman, Money.of("100"), new EqualSplit(List.of(aman, riya)));
        service.addExpense(flat, "Internet", riya, Money.of("60"), new EqualSplit(List.of(aman, riya)));

        assertEquals(Money.of("20"), service.amountOwed(flat, riya, aman));
        assertEquals(Money.ZERO, service.amountOwed(flat, aman, riya));
    }

    @Test
    void simplificationRemovesTheMiddleman() {
        // Aman owes Riya 10 and Riya owes Kabir 10, so Aman can pay Kabir directly.
        service.addExpense(flat, "Tea", riya, Money.of("20"), new EqualSplit(List.of(aman, riya)));
        service.addExpense(flat, "Snacks", kabir, Money.of("20"), new EqualSplit(List.of(riya, kabir)));

        assertEquals(2, service.outstandingDebts(flat).size());
        assertEquals(List.of(new Transaction(aman, kabir, Money.of("10"))), service.simplifiedDebts(flat));
    }

    @Test
    void settleUpReducesTheDebt() {
        service.addExpense(flat, "Groceries", aman, Money.of("900"), new EqualSplit(List.of(aman, riya, kabir)));

        service.settleUp(flat, riya, aman, Money.of("120"));

        assertEquals(Money.of("180"), service.amountOwed(flat, riya, aman));
    }

    @Test
    void cannotSettleMoreThanIsOwed() {
        service.addExpense(flat, "Groceries", aman, Money.of("900"), new EqualSplit(List.of(aman, riya, kabir)));

        assertThrows(IllegalArgumentException.class, () -> service.settleUp(flat, riya, aman, Money.of("301")));
    }

    @Test
    void onlyMembersCanBeInAnExpense() {
        assertThrows(NotAGroupMemberException.class, () -> service.addExpense(
                flat, "Movie", outsider, Money.of("500"), new EqualSplit(List.of(aman, riya))));
        assertThrows(NotAGroupMemberException.class, () -> service.addExpense(
                flat, "Movie", aman, Money.of("500"), new EqualSplit(List.of(aman, outsider))));
    }

    @Test
    void newMemberCanJoinLater() {
        service.addMember(flat, outsider);

        service.addExpense(flat, "Pizza", outsider, Money.of("400"), new EqualSplit(List.of(outsider, aman)));

        assertEquals(Money.of("200"), service.amountOwed(flat, aman, outsider));
    }

    @Test
    void rejectsInvalidAmountsAndUnknownGroups() {
        EqualSplit split = new EqualSplit(List.of(aman, riya));

        assertThrows(IllegalArgumentException.class, () -> service.addExpense(flat, "x", aman, Money.ZERO, split));
        assertThrows(IllegalArgumentException.class,
                () -> service.addExpense(flat, "x", aman, new BigDecimal("10.005"), split));
        assertThrows(GroupNotFoundException.class,
                () -> service.addExpense("G404", "x", aman, Money.of("10"), split));
    }

    @Test
    void listenersHearAboutExpensesAndSettlements() {
        List<String> events = new ArrayList<>();
        service.addListener(new ExpenseListener() {
            @Override
            public void onExpenseAdded(Group group, Expense expense) {
                events.add("expense " + expense.description());
            }

            @Override
            public void onSettlement(Group group, Transaction payment) {
                events.add("settled " + payment.amount());
            }
        });

        service.addExpense(flat, "Rent", aman, Money.of("30000"), new EqualSplit(List.of(aman, riya, kabir)));
        service.settleUp(flat, kabir, aman, Money.of("10000"));

        assertEquals(List.of("expense Rent", "settled 10000.00"), events);
    }
}
