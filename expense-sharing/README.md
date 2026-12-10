# Expense sharing

A Splitwise style system for groups of people who share costs, such as flatmates or friends on a trip.

## Requirements

1. Users belong to groups. Members can be added to a group later.
2. A member adds an expense that they paid for, and chooses how it is split among members:
   - **Equal**: everyone pays the same share.
   - **Exact**: each person pays a given amount, and the amounts must add up to the total.
   - **Percentage**: each person pays a given percentage, and the percentages must add up to 100.
3. Shares must always add up to the exact total, down to the paisa. 100 split three ways is 33.34, 33.33 and 33.33.
4. The system shows how much one user owes another, and each user's net balance in the group.
5. If A owes B and B also owes A, the two debts cancel out.
6. A user can settle up by recording a payment, but cannot pay more than they owe.
7. The system suggests a short list of payments that clears every balance in the group.
8. Other parts of the app (notifications, activity feed) can react to new expenses and settlements.

## Class diagram

```mermaid
classDiagram
    class ExpenseService {
        +createGroup(String, Collection~User~) Group
        +addMember(String groupId, User)
        +addExpense(String groupId, String, User paidBy, BigDecimal, SplitStrategy) Expense
        +settleUp(String groupId, User from, User to, BigDecimal) Transaction
        +amountOwed(String groupId, User debtor, User creditor) BigDecimal
        +netBalances(String groupId) Map~User, BigDecimal~
        +simplifiedDebts(String groupId) List~Transaction~
        +addListener(ExpenseListener)
    }
    class Group {
        -Set~User~ members
        -List~Expense~ expenses
        +isMember(User) boolean
    }
    class BalanceSheet {
        -Map~User, Map~User, BigDecimal~~ balances
        +recordExpense(Expense)
        +recordPayment(User, User, BigDecimal)
        +amountOwed(User, User) BigDecimal
        +netBalances() Map~User, BigDecimal~
    }
    class DebtSimplifier {
        +simplify(Map~User, BigDecimal~) List~Transaction~
    }
    class SplitStrategy {
        <<interface>>
        +participants() Set~User~
        +split(BigDecimal total) List~Split~
    }
    class ExpenseListener {
        <<interface>>
        +onExpenseAdded(Group, Expense)
        +onSettlement(Group, Transaction)
    }
    class Expense {
        <<record>>
        String id
        User paidBy
        BigDecimal amount
        List~Split~ splits
    }
    class Split {
        <<record>>
        User user
        BigDecimal amount
    }
    class Transaction {
        <<record>>
        User from
        User to
        BigDecimal amount
    }

    ExpenseService "1" o-- "many" Group
    ExpenseService --> DebtSimplifier
    ExpenseService --> "many" ExpenseListener : notifies
    ExpenseService ..> SplitStrategy : uses
    Group *-- BalanceSheet
    Group *-- "many" Expense
    Expense *-- "many" Split
    SplitStrategy <|.. EqualSplit
    SplitStrategy <|.. ExactSplit
    SplitStrategy <|.. PercentageSplit
    DebtSimplifier ..> Transaction : creates
```

## Design patterns

| Pattern | Where | Why |
|---|---|---|
| Strategy | `SplitStrategy` with `EqualSplit`, `ExactSplit`, `PercentageSplit` | Each split type has its own validation and rounding rules. Adding a "by shares" split means one new class, and `ExpenseService` stays the same. |
| Observer | `ExpenseListener` | The service announces events without knowing who listens. Notifications or an activity feed can be added as listeners. |
| Facade | `ExpenseService` | One entry point that validates input, locks the group, updates balances and notifies listeners. |

## Design decisions

**Rounding.** Amounts are split in whole paise (`long` cents) and leftover paise go one each to the first participants. That keeps every split exact, which floating point or naive `BigDecimal` division would not.

**Pairwise balances.** `BalanceSheet` keeps a symmetric table where `balances[a][b] > 0` means b owes a. Recording "b owes a" also records the negative on the other side, so debts in opposite directions cancel out automatically.

**Simplifying debts.** `DebtSimplifier` uses the common greedy approach. It works from each person's net balance, matches the biggest creditor with the biggest debtor, settles the smaller amount and repeats. Each step clears at least one person, so a group of n people needs at most n minus 1 payments. Finding the true minimum number of payments is NP hard, so the greedy result is a practical answer. The demo shows three pairwise debts turning into two payments.

**Thread safety.** Each group is locked while it changes, so two expenses added to the same group at the same time cannot corrupt its balances. Different groups do not block each other.

## Run

```bash
./mvnw -pl expense-sharing test
./mvnw -pl expense-sharing compile exec:java
```
