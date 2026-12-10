# Low level design in Java

Four low level design problems that come up often in Java interviews, written in plain Java 21 with no framework. Each problem is its own Maven module with a README that lists the requirements, shows a class diagram and explains which design patterns are used and why. Every module has JUnit tests and a small console demo.

| Problem | What it covers | Patterns |
|---|---|---|
| [Parking lot](parking-lot) | Spot allocation by vehicle size, hourly fees, two cars arriving at once | Strategy, Decorator, Facade, Factory method |
| [Expense sharing](expense-sharing) | Equal, exact and percentage splits, who owes whom, fewer payments to settle up | Strategy, Observer, Facade |
| [Movie ticket booking](movie-ticket-booking) | Holding seats for a few minutes, payment, booking status rules | Strategy, Decorator, Repository, state machine on an enum |
| [LRU cache](lru-cache) | O(1) get and put with a hash map and a doubly linked list, pluggable eviction | Strategy, static factory methods |

## How to run

You need JDK 21 or newer. Maven does not have to be installed because the Maven wrapper downloads it on first use.

```bash
# build everything and run all tests
./mvnw verify

# run the tests or the demo of one problem
./mvnw -pl parking-lot test
./mvnw -pl parking-lot compile exec:java
```

On Windows use `mvnw.cmd` instead of `./mvnw`.

## Design principles used across the modules

- **Single responsibility.** Each class has one reason to change. For example `BalanceSheet` only tracks balances and `DebtSimplifier` only computes suggested payments.
- **Open for extension, closed for modification.** A new pricing rule, split type or eviction policy is a new class that implements an existing interface. The service classes do not change.
- **Liskov substitution.** Every implementation of an interface can be used wherever the interface is expected, and the tests run the same scenarios against different implementations.
- **Interface segregation.** Interfaces are small, usually one or two methods (`PricingStrategy`, `PaymentGateway`, `SpotAllocationStrategy`).
- **Dependency inversion.** Services receive their collaborators through the constructor as interfaces. Time comes from an injected `java.time.Clock`, so tests can move time forward instead of sleeping.

## Project layout

```
low-level-design
├── pom.xml                  parent build (Java 21, JUnit 6)
├── parking-lot
├── expense-sharing
├── movie-ticket-booking
└── lru-cache
```

Each module follows the usual `src/main/java` and `src/test/java` layout under the package `com.akhil.lld`.
