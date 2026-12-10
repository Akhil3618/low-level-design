package com.akhil.lld.expense.balance;

import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Transaction;
import com.akhil.lld.expense.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtSimplifierTest {

    private final User a = new User("a", "A");
    private final User b = new User("b", "B");
    private final User c = new User("c", "C");
    private final User d = new User("d", "D");

    private final DebtSimplifier simplifier = new DebtSimplifier();

    @Test
    void matchesLargestDebtorWithLargestCreditor() {
        Map<User, BigDecimal> balances = new LinkedHashMap<>();
        balances.put(a, Money.of("60"));
        balances.put(b, Money.of("40"));
        balances.put(c, Money.of("-70"));
        balances.put(d, Money.of("-30"));

        List<Transaction> payments = simplifier.simplify(balances);

        assertEquals(List.of(
                new Transaction(c, a, Money.of("60")),
                new Transaction(d, b, Money.of("30")),
                new Transaction(c, b, Money.of("10"))), payments);
    }

    @Test
    void settledGroupNeedsNoPayments() {
        assertTrue(simplifier.simplify(Map.of(a, Money.ZERO, b, Money.ZERO)).isEmpty());
    }

    @Test
    void rejectsBalancesThatDoNotAddUpToZero() {
        assertThrows(IllegalArgumentException.class,
                () -> simplifier.simplify(Map.of(a, Money.of("10"), b, Money.of("-5"))));
    }
}
