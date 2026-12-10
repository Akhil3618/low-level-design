package com.akhil.lld.expense.split;

import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SplitStrategyTest {

    private final User aman = new User("u1", "Aman");
    private final User riya = new User("u2", "Riya");
    private final User kabir = new User("u3", "Kabir");

    @Test
    void equalSplitGivesLeftoverPaiseToFirstParticipants() {
        List<Split> splits = new EqualSplit(List.of(aman, riya, kabir)).split(Money.of("100"));

        assertEquals(List.of(
                new Split(aman, Money.of("33.34")),
                new Split(riya, Money.of("33.33")),
                new Split(kabir, Money.of("33.33"))), splits);
    }

    @Test
    void equalSplitRejectsDuplicateParticipants() {
        assertThrows(InvalidSplitException.class, () -> new EqualSplit(List.of(aman, aman)));
    }

    @Test
    void exactSplitMustAddUpToTotal() {
        ExactSplit split = new ExactSplit(Map.of(aman, Money.of("40"), riya, Money.of("50")));

        assertThrows(InvalidSplitException.class, () -> split.split(Money.of("100")));
    }

    @Test
    void exactSplitKeepsTheGivenAmounts() {
        Map<User, BigDecimal> amounts = new LinkedHashMap<>();
        amounts.put(aman, Money.of("40"));
        amounts.put(riya, Money.of("60"));

        assertEquals(List.of(new Split(aman, Money.of("40")), new Split(riya, Money.of("60"))),
                new ExactSplit(amounts).split(Money.of("100")));
    }

    @Test
    void percentageSplitDividesByShare() {
        List<Split> splits = new PercentageSplit(percentages("50", "30", "20")).split(Money.of("1000"));

        assertEquals(List.of(
                new Split(aman, Money.of("500")),
                new Split(riya, Money.of("300")),
                new Split(kabir, Money.of("200"))), splits);
    }

    @Test
    void percentageSplitAlwaysAddsUpToTotal() {
        List<Split> splits = new PercentageSplit(percentages("33.33", "33.33", "33.34")).split(Money.of("10"));

        assertEquals(List.of(
                new Split(aman, Money.of("3.34")),
                new Split(riya, Money.of("3.33")),
                new Split(kabir, Money.of("3.33"))), splits);
    }

    @Test
    void percentagesMustAddUpToHundred() {
        assertThrows(InvalidSplitException.class, () -> new PercentageSplit(percentages("50", "30", "10")));
    }

    private Map<User, BigDecimal> percentages(String forAman, String forRiya, String forKabir) {
        Map<User, BigDecimal> percentages = new LinkedHashMap<>();
        percentages.put(aman, new BigDecimal(forAman));
        percentages.put(riya, new BigDecimal(forRiya));
        percentages.put(kabir, new BigDecimal(forKabir));
        return percentages;
    }
}
