---
description: Optional exercises. Turn a limit of the current API into a new contract, and two of them into code with tests.
---

# API extensions

These optional exercises are part of the [extra exercises](../EXTRA-EXERCISES.md). Each one changes the API contract on purpose; two of them ask for code, and three for a written design. Start from the current behavior in [API behavior and limits](../../api/BEHAVIOUR-AND-LIMITS.md).

**Goal:** tell the implemented baseline apart from work that needs a new contract and a new implementation.

## Reasonable extension exercises

Choose one exercise at a time:

1. **Filtering and pagination:** define allowed filters, stable ordering and page size, and keep the 404 for an unknown portfolio; then update the port (`TransactionPort`), both adapters in `portfolio.adapter.out.persistence` and the tests. [History and scale](../../architecture/aggregates/02-HISTORY-AND-SCALE.md) prepares this one. Look first for everybody who reads the whole history today, the front end included, and say in your contract what happens to them. Look at the running front end: its unit tests do not notice the change.
2. **Explicit quote freshness:** decide which timestamp represents the source quote and how stale data is rejected or displayed. Look at the sample answers in the documentation of each provider: they show the time or the date that it sends. The adapters do not read it today.
3. **Validation contract:** define missing, null and blank fields, precedence when several inputs are invalid, and the intended HTTP representation. The portfolio name ([US-01](../../api/US-01-CREATE-PORTFOLIO.md#details-and-limits)) and the amount of a deposit ([US-04](../../api/US-04-DEPOSIT-FUNDS.md#request-example)) already have such a contract. A missing quantity is only read as 0, which gives 400 `Invalid Quantity`. A blank portfolio ID gives 400, but nobody has defined its body. Malformed JSON has no contract. Say also whether your contract covers register and sign-in.
4. **History evidence:** specify whether per-lot sale allocations must survive depletion before designing storage. Read first [why depleted lots are removed](<../../Remove Lots with Zero Remaining Quantity from Portfolio Aggregate.md>).
5. **Alternative business rules:** define fees in a separate extension contract. If you have done [Lab 2](../../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md), you can write the full API contract of its lot selection policies instead: the values, the errors, the order of equal lots and the old portfolios.

**What to deliver**

| Exercise | Hand in | Time |
|---|---|---|
| 1 and 3 | The contract, then the code and its tests | 6 to 8 hours each |
| 2, 4 and 5 | A written design: the contract or decision, worked examples and a test plan. No code is needed. | About 3 hours each |

{% hint style="warning" %}

**Discussed is not built.** Fee accounting, tax reports and benchmark comparisons are not baseline endpoints. Watchlists are missing from the baseline too: you build them in [Lab 3](../../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md). A design document or a feature file that mentions a feature is no evidence that the code exists.

{% endhint %}

If you build one as a new feature, give it its own package, for example `fee/` with `domain`, `application.port.in`, `application.port.out`, `application.service`, `adapter.in.web` and `adapter.out.persistence`. Add the new feature on purpose to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 9 and 10 already check new features. If you change a portfolio use case instead, keep `UserId` as its first parameter (rule 14). See [the architecture map](../../architecture/ARCHITECTURE-MAP.md).

## Turn former ambiguities into a review exercise

For a sale, compare the actual behavior with a proposed alternative:

- Invalid ticker syntax currently fails at the controller boundary. What test would distinguish that from checking portfolio existence first?
- A complete sale currently leaves an empty holding. What API, reporting and persistence changes would be needed to remove it instead?

Write a short decision and examples for the alternative. Keep them labeled as proposed behavior. The [sale reference](../../api/US-07-SELL-STOCKS.md) describes the current behavior; this exercise asks you to reason about a deliberate change to it.

---

[Extra exercises](../EXTRA-EXERCISES.md) · [Back to the API reference](../../stock-portfolio-api-specification.md)
