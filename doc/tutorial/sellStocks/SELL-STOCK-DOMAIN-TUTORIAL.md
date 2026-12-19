---
description: Learn the sale rules in three short sessions, using plain Java objects and JUnit.
icon: cube
---

# Sell Stock: The Domain-Only Learning Path

This path covers Stages 1–3 of the [Sell Stock Deep Dive](SELL-STOCK-TUTORIAL.md). No database, web server or API key is needed.

**Prerequisites:** Java classes, interfaces and basic assertions. If the business terms are new, read the [shared vocabulary](UBIQUITOUS-LANGUAGE.md) first.

## 1. Calculate the expected behavior

Read [Stage 1: specify the sale](SELL-STOCK-01-BEHAVIOUR.md). Work through the example with two purchase lots and a sale of 12 shares.

Before continuing, explain why cash increases by 1800.00 while profit is only 560.00. These values describe different things: proceeds and proceeds minus historical cost.

## 2. Test through the aggregate root

Read [Stage 2: model and test the aggregate](SELL-STOCK-02-DOMAIN-TEST.md), then run:

```bash
./mvnw test -Dtest=PortfolioTest,HoldingTest
```

To run every fast test (domain, application services and architecture rules; no Docker), use `./mvnw test -Dgroups=fast`.

`Portfolio` is the aggregate root. `Holding` and `Lot` are child entities. They live in the portfolio domain package (`portfolio.domain`); their tests use the same package, under `src/test/java/.../portfolio/domain/`. The aggregate-level test checks the sale result and the cash update together; a holding-level test can check FIFO without observing portfolio cash.

![Domain model: Portfolio contains holdings and purchase lots](../../../.gitbook/assets/sell-domain-model.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-model.svg)

A successful unit test demonstrates the assertions made for its inputs. It does not establish database atomicity, concurrent-request safety or that every public mutation path preserves every invariant.

## 3. Trace the FIFO loop

Read [Stage 3: follow the FIFO algorithm](SELL-STOCK-03-FIFO.md). Use the diagram to predict the remaining quantity after each iteration, then compare your prediction with the code.

![FIFO sale of 12 shares: check availability, consume 10 from Lot 1 and 2 from Lot 2, leaving 3 shares](../../../.gitbook/assets/sell-domain-fifo.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-fifo.svg)

Depleted lots are removed during the loop. The empty holding itself remains in the portfolio after a complete sale. Rehydration inserts lots by purchase time; equal timestamps do not have an explicit secondary ordering rule.

{% hint style="success" %}

**Stop here for a first lesson.** You can explain and test the business operation without studying HTTP or persistence. When ready, [Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md) connects this model to the rest of the application.

{% endhint %}

## Practice at increasing difficulty

### Trace a purchase

Write a short trace of `Portfolio.buy`: validation, lot creation and the cash change. Compare it with a sale. Explain why buying creates a lot while selling may consume several lots.

### Explain identity and value

Why is `Lot` an entity while `Ticker` is a value object? Why is `PortfolioId` a value object even though it represents identity? Use equality and state changes in your answer.

### Explain the guard on the boundary

The build keeps every business change in `Portfolio` ([Stage 3](SELL-STOCK-03-FIFO.md#let-the-compiler-guard-the-root)). See it work in a practice copy:

1. In `PortfolioStockOperationsService.sellStock`, replace `portfolio.sell(ticker, quantity, price)` with `portfolio.getHolding(ticker).sell(quantity, price)`. Run `./mvnw compile`, read the error, then undo the change.
2. Add these lines to the same method, before the sale, with the imports they need. They compile. Run `./mvnw test -Dgroups=architecture`, read the rule 13 failure, then undo the change.

   ```java
   portfolio.getHolding(ticker).addLotFromPersistence(
           new Lot(LotId.generate(), quantity, quantity, price, LocalDateTime.now()));
   ```

Then explain:

- What would break if step 1 compiled? Think about shares and cash.
- Why are `Holding.sell` and `Lot.reduce` package-private and not `private`?
- Why can `HoldingTest` still call `holding.sell(...)`?
- Why does `addLotFromPersistence` stay public, and why must a service never call it?

### Extend the rules: maximum sale percentage

This rule is the optional [maximum sale percentage](../../extra-exercises/coding/MAX-SALE-PERCENTAGE.md) extra exercise. The current application has no such rule:

- Positive sales of at most 10 shares have no additional percentage restriction.
- A sale of more than 10 shares may consume at most 50% of the holding.
- Existing availability checks still apply.

![Allowed and forbidden sales by shares held and shares to sell: up to 10 is always allowed, above 10 the limit is half the holding](../../../.gitbook/assets/sell-max-sale-rule.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-max-sale-rule.svg)

Choose a place for the rule, justify the choice and add an `ExcessiveSaleException`. Put it in the portfolio domain package (`portfolio.domain`), next to `ConflictQuantityException`, and make it extend `DomainException` (from `shared.domain`) like the other domain exceptions. Test a holding of 30 shares: selling 10 succeeds, selling 15 succeeds, and selling 16 fails without changing cash or lots. Also test an insufficient-shares request and zero quantity.

For each test, start from a fresh portfolio. Do not let an earlier sale change the preconditions of the next example.

Full statement and deliverables: [Maximum sale percentage](../../extra-exercises/coding/MAX-SALE-PERCENTAGE.md), one of the optional coding exercises. The 30-share cases above are extra test ideas for it.

## Further study

- [Application orchestration](SELL-STOCK-05-ORCHESTRATION.md): why the service loads, delegates and saves.
- [Persistence](SELL-STOCK-06-PERSISTENCE.md): how plain Java state is mapped to storage.
- [Consistency](SELL-STOCK-07-CONSISTENCY.md): what transactions and concurrency control add.
- [Extra exercises](../../extra-exercises/EXTRA-EXERCISES.md): optional practice beyond the learning path.

## References

* Evans, Eric. _Domain-Driven Design: Tackling Complexity in the Heart of Software._ Addison-Wesley, 2003.
* Fowler, Martin. "AnemicDomainModel." _martinfowler.com_, 2003. https://martinfowler.com/bliki/AnemicDomainModel.html
* Fowler, Martin. _Refactoring: Improving the Design of Existing Code._ 2nd ed., Addison-Wesley, 2018. (Primitive Obsession code smell.)
* North, Dan. "Introducing BDD." _Better Software_, March 2006. https://dannorth.net/introducing-bdd/
* Vernon, Vaughn. _Implementing Domain-Driven Design._ Addison-Wesley, 2013.

---

[Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
