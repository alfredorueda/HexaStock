---
description: Optional coding exercise. Add a new business rule to the Portfolio aggregate and decide where it belongs.
---

# Maximum sale percentage

This optional coding exercise adds a new invariant to the sale: a sale of more than 10 shares may take at most half of a holding.

**Type:** Mixed (Design + Coding + Reasoning) · **After:** [Stage 9](../../tutorial/sellStocks/SELL-STOCK-09-VERIFICATION.md), or the [domain-only path](../../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md)

**Goal:** Implement a non-trivial business invariant using Domain-Driven Design principles. **Time:** about 3 hours.

{% hint style="warning" %}

**This exercise changes the specification.** Work in a separate practice copy. The new rule rejects the FIFO-2 acceptance example (selling 12 of 15 shares), so revise that example in your copy and keep the original in the baseline. FIFO-1 uses the same two lots: if you change them, its numbers change too. A few existing tests also sell more than half of a holding (look in `HoldingTest`, `PortfolioTest`, `HoldingPerformanceCalculatorTest` and, with Docker, `PortfolioTradingRestIntegrationTest`): revise the ones that fail.

{% endhint %}

## Business Rules

In a single sell transaction, a portfolio must respect the following rules **per holding (per ticker)**:

### Rule 1 — Small sells are always allowed

A portfolio may sell **up to 10 shares** (`ShareQuantity.of(10)`) of a holding **without any percentage restriction**, as long as enough shares exist.

### Rule 2 — Large sells are limited

When selling **more than 10 shares** in a single transaction, the portfolio **cannot sell more than 50% of the shares of the affected holding**.

The percentage is calculated using the number of shares **held before the sale** (`getTotalShares()` returns `ShareQuantity`).

> **Formal rule:**
>
> - First apply the existing checks. The quantity must be positive and the holding must cover it.
> - The new limit allows up to 10 shares regardless of the percentage.
> - Above 10, require `sharesToSell.value() <= holdingSharesBefore.value() / 2`. With positive integer counts, integer division rounds down, as needed for an odd holding.

![Allowed and forbidden sales by shares held and shares to sell, with Examples 1 to 4 plotted; FIFO-2 (12 of 15) falls in the forbidden region](../../../.gitbook/assets/sell-max-sale-rule.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-max-sale-rule.svg)

## Clarifications

* The rule applies **per holding (per ticker)**, not to the whole portfolio.
* The rule is **not** evaluated per lot.
* The invariant must be checked **before any state change occurs**.
* The existing checks still apply: a sale of zero shares, or of more shares than the holding has, is rejected as today.

## Examples (AAPL)

### Example 1 — Valid (✅ small sell)

* AAPL holding has `ShareQuantity.of(3)` shares
* Sell request: `ShareQuantity.of(1)`

Result: allowed.

### Example 2 — Valid (✅ boundary case)

* AAPL holding has `ShareQuantity.of(12)` shares
* Sell request: `ShareQuantity.of(10)`

Result: allowed.

### Example 3 — Valid (✅ large sell within limit)

* AAPL holding has `ShareQuantity.of(22)` shares
* Sell request: `ShareQuantity.of(11)`

50% of 22 = 11 → allowed.

### Example 4 — Invalid (❌ large sell exceeding limit)

* AAPL holding has `ShareQuantity.of(20)` shares
* Sell request: `ShareQuantity.of(11)`

50% of 20 = 10 → not allowed.

Result: throw `ExcessiveSaleException`.
No state must change.

## What to Deliver

### 1. Design Decision (written explanation)

Decide **where this invariant should be implemented**:

* `PortfolioRestController`
* `PortfolioStockOperationsService`
* `Portfolio.sell()`
* `Holding.sell()`

Justify your choice using DDD concepts:

* Aggregate boundaries
* Invariants
* Encapsulation of business rules

### 2. Implementation (code)

* Enforce the rule in the appropriate domain class
* Introduce a new domain exception: `ExcessiveSaleException` in the `portfolio.domain` package, next to `ConflictQuantityException`. Make it extend `DomainException` (from `shared.domain`), like the other domain exceptions
* Ensure the invariant is validated **before any mutation**

The exercise ends in the domain. Optional: try a forbidden sale in the running application, look at the HTTP answer and improve it ([Stage 8](../../tutorial/sellStocks/SELL-STOCK-08-ERRORS.md)).

### 3. Test (code)

Write at least some tests proving:

* Selling **10 or fewer** shares always succeeds (if shares exist)
* Selling **more than 10** shares succeeds only if it is **≤ 50%** of the holding
* Selling **more than 10** shares and **exceeding 50%** fails with `ExcessiveSaleException`
* Tests run **without infrastructure** (pure domain unit tests using `ShareQuantity`, `Price`, etc.)

More test ideas, with a holding of 30 shares: selling 10 succeeds, selling 15 succeeds, and selling 16 fails without changing cash or lots. Also test a sale of more shares than the holding has, and a sale of zero shares. Start each test from a fresh portfolio, so that an earlier sale does not change the starting point of the next example.

Put the tests in `src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/` and tag the class with `@Tag("fast")`, like `PortfolioTest`. Then run `./mvnw test -Dgroups=fast` (no Docker needed).

### 4. Reflection (written)

* How would you support a future requirement where the 50% limit is **configurable per portfolio**?
* Would that change **where the invariant lives**? Why or why not?

---

## References

- Evans, Eric. *Domain-Driven Design: Tackling Complexity in the Heart of Software.* Addison-Wesley, 2003.
- Fowler, Martin. "AnemicDomainModel." *martinfowler.com*, 2003. <https://martinfowler.com/bliki/AnemicDomainModel.html>
- Vernon, Vaughn. *Implementing Domain-Driven Design.* Addison-Wesley, 2013.

---

[Extra exercises](../EXTRA-EXERCISES.md) · [Sell Stock Deep Dive](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md)
