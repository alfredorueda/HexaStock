---
description: Optional reasoning exercises, each one after a stage of the Sell Stock Deep Dive.
---

# Comprehension exercises

These optional exercises go with the [Sell Stock Deep Dive](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md). Each one asks for a short written answer about the code you have just read. Stages 3, 7 and 8 each have one or two exercises: do each one right after the stage named in its **After:** line.

![After Stage 3: Exercises 1 and 2. After Stage 7: Exercises 3 and 4. After Stage 8: Exercise 5](../../../.gitbook/assets/comprehension-exercise-menu.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/extra-exercises/comprehension/diagrams/Rendered/comprehension-exercise-menu.svg)

For coding practice, see the other [extra exercises](../EXTRA-EXERCISES.md).

---

## Exercise 1: Identify Aggregate Boundaries
**Type:** Reasoning / Explanation · **After:** [Stage 3](../../tutorial/sellStocks/SELL-STOCK-03-FIFO.md)

**Goal:** Understand why Portfolio is the aggregate root and what it protects.

**What to deliver:**
- [ ] A written explanation (300-500 words) answering:
  - Why is `Portfolio` the aggregate root instead of `Holding` or `Lot`?
  - If `Holding` became a separate aggregate, which rules would require coordination with `Portfolio`? How would you enforce them?
  - Why must balance (`Money`) updates and holding modifications happen together atomically?
  - What stops a service from calling `holding.sell(...)` directly, and why is that method package-private rather than `private`?
- [ ] Use concrete examples from the sell operation to support your reasoning
- [ ] See the guard work in a practice copy ([Stage 3](../../tutorial/sellStocks/SELL-STOCK-03-FIFO.md#let-the-compiler-guard-the-root)), undoing each change afterwards:
  1. In `PortfolioStockOperationsService.sellStock`, replace `portfolio.sell(ticker, quantity, price)` with `portfolio.getHolding(ticker).sell(quantity, price)`. Run `./mvnw compile`.
  2. Add these lines before the sale, with their imports. They compile; run `./mvnw test -Dgroups=architecture`.

     ```java
     portfolio.getHolding(ticker).addLotFromPersistence(
             new Lot(LotId.generate(), quantity, quantity, price,
                     LocalDateTime.now()));
     ```

  Explain both failures. Then explain why `HoldingTest` can still call `holding.sell(...)`, and why `addLotFromPersistence` stays public although a service must never call it.

---

## Exercise 2: Distinguish Value Objects from Entities
**Type:** Reasoning / Explanation · **After:** [Stage 3](../../tutorial/sellStocks/SELL-STOCK-03-FIFO.md)

**Goal:** Understand the difference between entities and value objects in DDD.

**What to deliver:**
- [ ] A written explanation (400-600 words) analyzing:
  - Why is `Ticker` a value object while `Lot` is an entity?
  - Why is `Money` a value object while `Portfolio` is an entity?
  - What would happen if `SellResult` had an ID and was persisted as an entity?
  - Why are `PortfolioId`, `HoldingId`, and `LotId` value objects even though they represent identity? (Hint: they are identity *values*, not entities themselves.)
- [ ] Propose converting `Ticker` into an entity with validation rules (e.g., must be uppercase, 1-5 characters). Would this be a good design? Why or why not? (Note: `Ticker` already validates its format at construction time as a Value Object.)

---

## Exercise 3: Trace the Buy Flow
**Type:** Execution Understanding / Documentation · **After:** [Stage 7](../../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md)

**Goal:** Understand how the `buyStock` use case mirrors the `sellStock` flow.

**What to deliver:**
- [ ] A written document (following [Stages 4–6 of the learning path](../../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md)) that traces the complete execution path for buying stocks
- [ ] Include: REST endpoint → Controller → Inbound Port → Application Service → Domain Model → Persistence
- [ ] Identify which classes validate business rules and where ACID guarantees are enforced
- [ ] Note one key difference between buy and sell operations, for example why buying adds one lot while a sale may consume several
- [ ] Pay attention to how `ShareQuantity`, `Price`, `Money`, and `Ticker` flow through the layers

**Tip:** `buyStock` receives the signed-in user first, to check that the portfolio is theirs. One sentence about it is enough; [Signing in, step by step](../../frontend/02-SIGNING-IN.md#two-questions-before-every-sale) explains the check.

---

## Exercise 4: Explain the Role of @Transactional
**Type:** Reasoning / Explanation · **After:** [Stage 7](../../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md)

**Goal:** Understand when and why Spring transactions are needed.

**What to deliver:**
- [ ] A written explanation answering:
  - Why is `@Transactional` on the application service, not the domain model?
  - What would happen if `portfolioPort.savePortfolio()` succeeds but `transactionPort.save()` fails?
  - Could the domain model enforce ACID guarantees itself? Why or why not?
- [ ] Propose a scenario where transaction management might fail and explain the consequences

---

## Exercise 5: Map Domain Exceptions to HTTP Status Codes
**Type:** Reasoning / Design · **After:** [Stage 8](../../tutorial/sellStocks/SELL-STOCK-08-ERRORS.md)

**Goal:** Understand how domain exceptions become HTTP responses.

**What to deliver:**
- [ ] A table mapping each exception that a purchase or a sale can meet to its appropriate HTTP status code
- [ ] For each mapping, explain WHY that status code is correct (not just "because that's what the code does")

**Tip:** to find the exceptions, look in `portfolio.domain`, `shared.domain`, `marketdata.domain` and `portfolio.application.exception`. After you write your table, compare it with the code. Three handlers do the mapping for portfolios and prices, one per package: `PortfolioExceptionHandler` (`portfolio.adapter.in.web`), `MarketDataExceptionHandler` (`marketdata.adapter.in.web`) and `SharedExceptionHandler` (`shared.adapter.in.web`). A fourth, `IdentityExceptionHandler`, answers for user accounts; leave it out of your table.

---

## References

- Cockburn, Alistair. "Hexagonal Architecture." 2005. <https://alistair.cockburn.us/hexagonal-architecture/>
- Evans, Eric. *Domain-Driven Design: Tackling Complexity in the Heart of Software.* Addison-Wesley, 2003.
- Fowler, Martin. "AnemicDomainModel." *martinfowler.com*, 2003. <https://martinfowler.com/bliki/AnemicDomainModel.html>
- Haerder, Theo, and Andreas Reuter. "Principles of Transaction-Oriented Database Recovery." *ACM Computing Surveys*, vol. 15, no. 4, 1983, pp. 287–317. <https://doi.org/10.1145/289.291>
- Vernon, Vaughn. *Implementing Domain-Driven Design.* Addison-Wesley, 2013.

---

Return to the [learning path](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) to continue, or pick another exercise from the stage map above. Compare your answers with a classmate: the differences show your assumptions about boundaries and invariants.
