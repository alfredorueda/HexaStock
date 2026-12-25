---
description: Optional exercises that deepen your understanding of the sale and the architecture. They sit outside the three course labs.
---

# Extra exercises (optional)

These exercises deepen your understanding of HexaStock. They are optional and sit outside the course labs, so do them when you want more practice. The course work is the [three labs](../labs/LABS.md).

There are two groups: comprehension exercises first, then optional coding exercises.

## Comprehension exercises

[Comprehension exercises](comprehension/SELL-STOCK-COMPREHENSION.md) ask for short written answers about the code you have just read. Each one follows a stage of the [Sell Stock Deep Dive](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md). They are numbered 1 to 5 in reading order.

| Exercise | After | You explain |
| --- | --- | --- |
| [1](comprehension/SELL-STOCK-COMPREHENSION.md#exercise-1-identify-aggregate-boundaries) | Stage 3 | Why `Portfolio` is the aggregate root |
| [2](comprehension/SELL-STOCK-COMPREHENSION.md#exercise-2-distinguish-value-objects-from-entities) | Stage 3 | Value objects and entities |
| [3](comprehension/SELL-STOCK-COMPREHENSION.md#exercise-3-trace-the-buy-flow) | Stage 7 | The buy flow, layer by layer |
| [4](comprehension/SELL-STOCK-COMPREHENSION.md#exercise-4-explain-the-role-of-transactional) | Stage 7 | Where `@Transactional` belongs |
| [5](comprehension/SELL-STOCK-COMPREHENSION.md#exercise-5-map-domain-exceptions-to-http-status-codes) | Stage 8 | Domain exceptions as HTTP status codes |

## Optional coding exercises

The first two exercises extend the baseline, so work in a separate practice copy. The kata is a project of its own, in a new repository.

| Exercise | You build | Start after |
| --- | --- | --- |
| [Maximum sale percentage](coding/MAX-SALE-PERCENTAGE.md) | A new sale invariant inside the `Portfolio` aggregate | Sell Stage 9, or the [domain-only path](../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) |
| [API extensions](coding/API-EXTENSIONS.md) | A new API contract. Filtering and validation also in code; quote freshness, history and fees on paper | The [API reference](../stock-portfolio-api-specification.md) |
| [Sell stocks kata](coding/sell-stocks-kata/README.md) | A small portfolio application from scratch, in four exercises: domain, ports, adapters, then two sales at once | Sell Stages 1–3 for exercise 1; Stages 4–9 for exercises 2 to 4 |

---

[The three labs](../labs/LABS.md) · [Sell Stock Deep Dive](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md)
