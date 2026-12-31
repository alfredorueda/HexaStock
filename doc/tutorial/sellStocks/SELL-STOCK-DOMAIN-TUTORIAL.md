---
description: Learn the sale rules in three short sessions, using plain Java objects and JUnit.
icon: cube
---

# Sell Stock: The Domain-Only Learning Path

This path covers Stages 1–3 of the [Sell Stock Deep Dive](SELL-STOCK-TUTORIAL.md). No database, web server or API key is needed.

You will need Java classes, interfaces and basic assertions. If the business terms are new, [try a sale of one share](../../learning/START-HERE.md) first. Use the [shared vocabulary](UBIQUITOUS-LANGUAGE.md) when you need a definition.

## 1. Calculate the expected behavior

Read [Stage 1: specify the sale](SELL-STOCK-01-BEHAVIOUR.md). Work through the example with two purchase lots and a sale of 12 shares.

Before continuing, explain why cash increases by 1800.00 while profit is only 560.00. These values describe different things: proceeds and proceeds minus historical cost.

## 2. Test through the aggregate root

Read [Stage 2: model and test the aggregate](SELL-STOCK-02-DOMAIN-TEST.md), then run:

```bash
./mvnw test "-Dtest=PortfolioTest,HoldingTest"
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

Depleted lots are removed during the loop. The empty holding itself remains in the portfolio after a complete sale. When two stored purchase times match, the lot bought first still comes first. JPA keeps that order in `purchaseOrder`.

{% hint style="success" %}

**Stop here for a first lesson.** You can now explain and test the sale in plain Java. Your test supplied the price of 150.00. When Alice sells through the web app, who supplies that price? [Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md) starts with what her browser sends.

{% endhint %}

## Further study

- [Application orchestration](SELL-STOCK-05-ORCHESTRATION.md): why the service loads, delegates and saves.
- [Persistence](SELL-STOCK-06-PERSISTENCE.md): how plain Java state is mapped to storage.
- [Consistency](SELL-STOCK-07-CONSISTENCY.md): what transactions and concurrency control add.
- [Comprehension exercises](../../extra-exercises/comprehension/SELL-STOCK-COMPREHENSION.md): optional written practice; Exercises 1 and 2 fit right after this path.

## References

* Evans, Eric. _Domain-Driven Design: Tackling Complexity in the Heart of Software._ Addison-Wesley, 2003.
* Fowler, Martin. "AnemicDomainModel." _martinfowler.com_, 2003. <https://martinfowler.com/bliki/AnemicDomainModel.html>
* Fowler, Martin. _Refactoring: Improving the Design of Existing Code._ 2nd ed., Addison-Wesley, 2018. (Primitive Obsession code smell.)
* North, Dan. "Introducing BDD." _Better Software_, March 2006. <https://dannorth.net/blog/introducing-bdd/>
* Vernon, Vaughn. _Implementing Domain-Driven Design._ Addison-Wesley, 2013.

---

[Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
