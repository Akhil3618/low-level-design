package com.akhil.lld.expense;

import com.akhil.lld.expense.model.Expense;
import com.akhil.lld.expense.model.Transaction;

/**
 * Observer that is told about new expenses and settlements, for example to send
 * notifications or write an activity feed. The service does not know what listeners do.
 */
public interface ExpenseListener {

    default void onExpenseAdded(Group group, Expense expense) {
    }

    default void onSettlement(Group group, Transaction payment) {
    }
}
