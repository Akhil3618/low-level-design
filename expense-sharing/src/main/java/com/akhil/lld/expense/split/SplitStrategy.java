package com.akhil.lld.expense.split;

import com.akhil.lld.expense.model.Split;
import com.akhil.lld.expense.model.User;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Strategy for dividing an expense among its participants.
 * Every implementation must return shares that add up to exactly the total.
 */
public interface SplitStrategy {

    Set<User> participants();

    List<Split> split(BigDecimal total);
}
