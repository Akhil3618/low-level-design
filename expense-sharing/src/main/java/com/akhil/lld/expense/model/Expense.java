package com.akhil.lld.expense.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record Expense(String id,
                      String description,
                      User paidBy,
                      BigDecimal amount,
                      List<Split> splits,
                      Instant createdAt) {

    public Expense {
        splits = List.copyOf(splits);
    }
}
