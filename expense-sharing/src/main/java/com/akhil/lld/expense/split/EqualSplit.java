package com.akhil.lld.expense.split;

import com.akhil.lld.expense.model.Money;
import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Divides the total equally. When it does not divide evenly, the leftover paise
 * go one each to the first participants, so 100 split three ways is 33.34, 33.33, 33.33.
 */
public final class EqualSplit implements SplitStrategy {

    private final Set<User> participants;

    public EqualSplit(List<User> participants) {
        if (participants.isEmpty()) {
            throw new InvalidSplitException("an equal split needs at least one participant");
        }
        this.participants = new LinkedHashSet<>(participants);
        if (this.participants.size() != participants.size()) {
            throw new InvalidSplitException("a participant is listed more than once");
        }
    }

    @Override
    public Set<User> participants() {
        return Set.copyOf(participants);
    }

    @Override
    public List<Split> split(BigDecimal total) {
        long totalCents = Money.toCents(total);
        int count = participants.size();
        long baseShare = totalCents / count;
        long leftover = totalCents % count;

        List<Split> splits = new ArrayList<>(count);
        int index = 0;
        for (User user : participants) {
            long share = baseShare + (index < leftover ? 1 : 0);
            splits.add(new Split(user, Money.fromCents(share)));
            index++;
        }
        return splits;
    }
}
