---
description: Let each portfolio choose how a sale picks its lots (FIFO, LIFO or HIFO), with the rules in the domain.
---

# Lab 2 · Lot selection policies

**About 8 to 10 hours** for the mandatory part, sections 1 to 3. Read [stages 1 to 3](../../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) of the Sell Stock Deep Dive first: they cover the domain and its FIFO rule. Section 3 also builds on stages 4 to 9, which you read for Lab 1.

The teaching scenario is a product team requesting alternative lot-selection policies for simulations. Your task is to add those policies while keeping business decisions in the domain and making the necessary contract and persistence changes explicit.

**Baseline:** `main` implements FIFO. LIFO, HIFO and specific-lot selection below are requirements of this lab. They are new features, and they say nothing about which methods tax law permits.

## 1. Define the behavior before choosing a pattern

Mandatory requirements:

1. A portfolio receives its policy when created.
2. The policy is persisted as aggregate state and cannot be changed after creation.
3. Omitted policy means FIFO, preserving existing clients' behavior. The front end, for example, sends only a name.
4. Every sale uses that portfolio's policy.
5. Support FIFO, LIFO and HIFO; keep the existing FIFO behavior covered by tests.

| Policy | Selection rule |
|---|---|
| FIFO | Oldest purchase first |
| LIFO | Newest purchase first |
| HIFO | Highest unit purchase price first |

Specify a deterministic secondary order for ties. For example, HIFO can break equal prices by purchase timestamp and then lot ID. Document the chosen ordering and preserve it across save/reload. Then try it with lots bought one straight after another, in both databases. The current timestamp ordering does not itself define a stable tie-breaker across storage implementations.

**Checkpoint:** explain why merely sorting by price is insufficient for two lots with the same price.

## 2. Calculate and test a shared example

Use three chronologically ordered lots and sell 12 shares at $150:

| Lot | Quantity | Unit price |
|---|---:|---:|
| Oldest | 10 | $100 |
| Middle | 8 | $130 |
| Newest | 5 | $110 |

| Policy | Consumed shares | Cost basis | Proceeds | Profit |
|---|---|---:|---:|---:|
| FIFO | 10 oldest + 2 middle | $1,260 | $1,800 | $540 |
| LIFO | 5 newest + 7 middle | $1,460 | $1,800 | $340 |
| HIFO | 8 middle + 4 newest | $1,480 | $1,800 | $320 |

![FIFO, LIFO and HIFO on the same three lots: cost basis $1,260, $1,460 and $1,480](../../../.gitbook/assets/lot-selection-policies.png)

[Open the full-size chart (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-2-lot-selection/diagrams/Rendered/lot-selection-policies.svg)

All three leave 11 shares and credit $1,800. Their remaining lots and cost basis differ. Check the calculations before implementing a strategy.

Add tests for a single lot, partial consumption, a sale spanning lots, exact depletion, ordering ties, an unknown policy at the input boundary, a missing holding, and an excessive quantity. A rejected sale must leave cash and lots unchanged. Do not remove a partially consumed lot or mutate the stored list's canonical order accidentally while selecting candidates.

Run the fast tests (domain included) without infrastructure:

```bash
./mvnw test -Dgroups=fast
```

Put new domain tests in `src/test/java/.../portfolio/domain` and tag the class `@Tag("fast")`, like `PortfolioTest`. Without the tag, `-Dgroups=fast` skips it.

## 3. Implement and connect the policy

Today a portfolio is created with `POST /api/portfolios` and `{"name": "Savings"}`. The controller takes the owner from the [signed-in user](../../frontend/02-SIGNING-IN.md), calls `PortfolioLifecycleUseCase.createPortfolio(user, name)`, and the domain runs `Portfolio.create(owner, name)`. The persistence adapters rebuild a stored portfolio with the constructor `Portfolio(id, owner, name, balance, createdAt)`. Your policy follows the same two paths.

The domain chooses and consumes lots (the note below the table says where each part can live). You may use a strategy interface, enum behavior or another cohesive design; justify the abstraction with the policies it supports. Avoid repeating policy switches in controllers, services and mappers.

| Layer | Package | Expected change |
|---|---|---|
| Domain | `portfolio/domain` | Policy state, selection behavior and invariants |
| Application | `portfolio/application` | Carry the creation choice and coordinate existing use cases; `UserId` stays the first parameter (rule 14) |
| REST | `portfolio/adapter/in/web` | Translate the new optional creation field, show the policy in the portfolio responses and define invalid-value responses |
| Persistence adapters | `portfolio/adapter/out/persistence/jpa` and `.../mongodb` | Map and restore the policy in both databases, without choosing the business algorithm |
| Bootstrap | `bootstrap` (`SpringAppConfig`) | Wiring changes only if the chosen design needs them |

A sub-package inside a layer, such as `portfolio/domain/lotselection`, is fine: rule 12 allows sub-packages inside a known layer. Java packages do not nest for access, so a class in `portfolio.domain.lotselection` cannot call the package-private `Holding.sell` or `Lot.reduce`. A strategy there chooses lots: it reads the lot getters and returns a plan, and `Holding` consumes the lots. A strategy that consumes lots itself belongs in `portfolio.domain`. If a new method changes a `Holding` or a `Lot`, keep it package-private and add it to `AggregateRootOnlyTest`; a method that only reads can be public.

A business change can legitimately affect DTOs and persistence mappings when it adds state. “Rules belong in the domain” does not mean that every other file must remain unchanged. Define how old persisted portfolios receive FIFO and how new data remains readable; the local `create-drop` setup is not a data migration strategy.

When you change a constructor or a use case, some existing tests stop compiling. Updating those calls is part of the lab, but the results that they expect must not change. You do not need to update `doc/openapi.yaml`.

The domain must not acquire Spring, JPA or MongoDB dependencies. Code that uses them would still compile, but `./mvnw test -Dgroups=architecture` fails (rule 1). Production port interfaces are in `portfolio/application/port/in` and `portfolio/application/port/out`, not in the domain package. Preserve the current transaction and concurrency mechanisms when connecting the new behavior.

REST tests already have a signed-in user: follow `PortfolioRestControllerTest`, or extend `AbstractPortfolioRestIntegrationTest` as the other tests in its package do. To try your policy in the running application, sign in [as in Lab 1](../lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md#see-your-prices-in-the-running-application) and use Swagger UI or `calls.http`. The front end cannot choose a policy, and its texts speak only of FIFO. The exact numbers of section 2 belong in tests with fixed prices. In the running application, use `mockfinhub` to get lots at different prices.

**Checkpoint:** save a non-FIFO portfolio, reload it and show that the next sale still uses its original policy.

## 4. Optional: specific lot identification

`SPECIFIC_ID` is an additional immutable portfolio policy. A sale for that policy must include chosen lot IDs and quantities. FIFO, LIFO and HIFO requests must reject explicit selections rather than silently ignoring them.

No request returns lot IDs today, so the client cannot know them. Add one that lists the open lots of a holding. For a portfolio of another user it answers 404, like the other portfolio requests: add it to `PortfolioOwnershipTest` and `PortfolioOwnershipRestIntegrationTest`, which check this for every request.

Define and test unknown IDs, lots belonging to another holding, duplicate IDs, nonpositive quantities, quantities above a lot's remainder and a selection total that differs from the requested sale quantity. You choose the HTTP answers, in line with the [error table](../../api/ERRORS.md). Validate the whole plan before mutation. An exposed lot ID is not inherently a boundary violation; the aggregate must still enforce ownership and consistency.

This is an optional extension. Assess it separately from the mandatory three-policy work.

## 5. Optional: verify both existing persistence adapters

`main` already contains JPA/MySQL and MongoDB adapters, and section 3 has extended both mappings. In this part you prove that both keep the policy, and compare their save/reload behavior.

Choose one persistence profile at runtime: `jpa` or `mongodb`. Reuse the existing portfolio and transaction ports, keep technology-specific types in adapters and run the relevant shared contracts (for example `JpaPortfolioRepositoryContractTest` and `MongoPortfolioRepositoryContractTest`) with `./mvnw clean verify`; Docker must be running. If you add a test to `AbstractPortfolioPortContractTest`, override it in both subclasses, as they do with the others. Without the override, the JPA one runs outside the transaction of `@DataJpaTest` and fails with `No EntityManager with actual transaction available`. Domain tests remain independent of the selected storage technology.

Also explain the different concurrency mechanisms: JPA uses a locking portfolio lookup; MongoDB uses version checks and transactions, with bounded application retry. Passing the same round-trip contract does not prove identical locking behavior. See [the concurrency lessons](../../tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md).

## Submission and assessment

Submit a brief behavior specification, the implementation, focused domain tests, adapter evidence for the supported storage profiles, and a short design decision. Identify any unsupported optional extension explicitly.

Assess correctness first, then responsibility placement, deterministic ordering, persistence fidelity, test quality and clarity. Optional work does not substitute for the mandatory behavior and should not penalize students who omit it. Course-specific grading weights remain with the instructor.

A good explanation can trace one sale from request to chosen lots and show which test would fail if the policy were ignored.

## References

- [Sell-stock walkthrough](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) and [architecture map](../../architecture/ARCHITECTURE-MAP.md).
- Eric Evans, *Domain-Driven Design*, 2003; Vaughn Vernon, *Implementing Domain-Driven Design*, 2013.
- Erich Gamma, Richard Helm, Ralph Johnson and John Vlissides, *Design Patterns*, 1994, for the Strategy pattern.

[The three labs](../LABS.md) · Previous: [Lab 1 · A new price provider](../lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) · Next: [Lab 3 · Watchlists and Market Sentinel](../lab-3-watchlists/LAB-3-WATCHLISTS.md)
