---
description: Let each portfolio choose how a sale picks its lots (FIFO, LIFO or HIFO), with the rules in the domain.
---

# Lab 2 · Lot selection policies

**Before class** · Use JDK 25, start Docker and run [00 - Check my environment](../LABS.md#public-checks) from a terminal or any Java IDE with Maven support. **All ten checks pass? Stop here until class.**

**During class** · Run `./mvnw test "-Dtest=Lab2Checks"` from the repository root (on Windows, use `.\mvnw.cmd`). The optional IntelliJ IDEA shortcut for ISD is **02 - Lab 2 - Lot selection**.

On the starter, **BUILD FAILURE** with 2 passes and 9 failures is expected. Only FIFO works. Aim for **11/11**.

<!-- handout: omit -->

**Where to start.** The nine failures describe three tasks. Choose the right lots (2), return the policy (4) and reject invalid input (3). Start with one LIFO sale in a domain test. For the example in section 2, the cost should change from 1,260 to 1,460. You can try that without a database.

**When to ask for help.** If 00 fails, check JDK 25 and Docker. If you are stuck, show your teacher the first error and the **Results** line. A compilation error means the tests could not start.

<details>

<summary>Lab 2 · What do the nine failures mean?</summary>

| Failing method | Cases | What to check |
| --- | --- | --- |
| `saleAndNextSale` | 2 | LIFO and HIFO still give the FIFO cost. Start with one domain test for LIFO. |
| `policySurvivesCreationAndReads` | 3 | Can the client see each policy after creating and reloading the portfolio? |
| `omittedPolicyIsVisibleAsFifo` | 1 | Does the response show FIFO when the client omits the policy? |
| `invalidPolicyCreatesNothing` | 3 | Reject null, unknown and empty values without creating a portfolio. |

If only the two sales stay red, check whether the sale actually uses the saved policy.

</details>

<details>

<summary>Using IntelliJ IDEA in class? Find the optional Run shortcut</summary>

![Expand All Configurations beside the green Run button and select 02](../../../.gitbook/assets/intellij-lab-runs.jpg)

Open [Lab2Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab2Checks.java) and use the green arrow beside one method to run or debug it. [Public checks and terminal commands](../LABS.md#public-checks).

</details>

<!-- handout: end-omit -->

**About 8 to 10 hours** for the mandatory part, sections 1 to 3. Read [stages 1 to 3](../../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) of the Sell Stock Deep Dive first: they cover the domain and its FIFO rule. Section 3 also builds on stages 4 to 9, which you read for Lab 1.

The teaching scenario is a product team requesting alternative lot-selection policies for simulations. Your task is to add those policies while keeping business decisions in the domain and making the necessary contract and persistence changes explicit.

**Baseline:** `main` implements FIFO. You add LIFO and HIFO in the required part. Specific-lot selection is optional. They are new features, and they say nothing about which methods tax law permits.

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

Preserve the purchase order when timestamps tie. The existing `fifoSurvivesTimestampTiesAndPrecisionLoss` contract stores lots with IDs in reverse lexical order, both at the same time and 100 microseconds apart. JPA uses `purchaseOrder` for ties and MongoDB keeps array order. A database can discard sub-millisecond precision. Use fixed timestamps in the test. Avoid sleeps.

For LIFO, consider how to reverse the purchase order. For HIFO, choose and document a deterministic rule for equal prices, including the case of equal timestamps. Check the resulting lot identities before and after reload. Section 3 describes the required storage evidence. Section 5 extends the comparison to both databases.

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

All three leave 11 shares and credit $1,800. Check the calculations before implementing a strategy. Also check the identities of the remaining lots. In purchase order, the balances are `0 / 6 / 5` for FIFO, `10 / 1 / 0` for LIFO and `10 / 0 / 1` for HIFO. Zero denotes a removed lot.

After saving and reloading, sell one more share at 150. Its cost should be 130, 130 and 110 respectively. For example, a LIFO portfolio that silently reverted to FIFO would charge 100 for that next share. For a rejected sale compare cash, lots and transaction history with the previous state.

Add tests for a single lot, partial consumption, a sale spanning lots, exact depletion, ordering ties, an unknown policy at the input boundary, a missing holding, and an excessive quantity. A rejected sale must leave cash and lots unchanged. Do not remove a partially consumed lot or mutate the stored list's canonical order accidentally while selecting candidates.

Run `./mvnw test -Dgroups=fast` (04) to check the domain without Docker.

Put new domain tests in `src/test/java/.../portfolio/domain` and tag the class `@Tag("fast")`, like `PortfolioTest`. Without the tag, `-Dgroups=fast` skips it.

## 3. Implement and connect the policy

Today a portfolio is created with `POST /api/portfolios` and `{"name": "Savings"}`. The controller takes the owner from the [signed-in user](../../frontend/02-SIGNING-IN.md), calls `PortfolioLifecycleUseCase.createPortfolio(user, name)`, and the domain runs `Portfolio.create(owner, name)`. The persistence adapters rebuild a stored portfolio with the constructor `Portfolio(id, owner, name, balance, createdAt)`. Your policy follows the same two paths.

Use `{"name":"Savings","lotSelectionPolicy":"HIFO"}` for a new portfolio. Omission selects FIFO. Reject explicit `null` and unknown names with 400 before creating a portfolio. A `String` field of a Java record is `null` in both cases, so it cannot tell a missing policy from an explicit `null`. A class with a setter can, and so can a `JsonNode` field. Older stored portfolios without the field still load as FIFO. Return the policy on creation, lookup and listing. Include an HTTP test of the existing request with just `name`.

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

When you change a constructor or a use case, some existing tests stop compiling. Updating those calls is part of the lab, but the results that they expect must not change. Keep the documented response codes for the existing portfolio routes in the core exercise. If the optional extension adds a route or a code, declare each code with `@ApiResponse` in the controller, add the path and its codes to `doc/openapi.yaml`, and test them: `OpenApiContractTest` fails if the two lists differ. Body schemas are outside the automated comparison. Document the new fields for your client, including what happens when the policy is omitted.

The domain must not acquire Spring, JPA or MongoDB dependencies. Code that uses them would still compile, but rule 1 fails when you run `./mvnw test -Dgroups=architecture` (05). Production port interfaces are in `portfolio/application/port/in` and `portfolio/application/port/out`, not in the domain package. Preserve the current transaction and concurrency mechanisms when connecting the new behavior.

REST tests already have a signed-in user: follow `PortfolioRestControllerTest`, or extend `AbstractPortfolioRestIntegrationTest` as the other tests in its package do. To try your policy in the running application, sign in [as in Lab 1](../lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md#see-your-prices-in-the-running-application) and use Swagger UI or `calls.http`. The front end cannot choose a policy, and its texts speak only of FIFO. The exact numbers of section 2 belong in tests with fixed prices. In the running application, use `mockfinhub` to get lots at different prices.

**Required evidence.** Test the mapping in both directions for each adapter, including a stored portfolio with no policy. In one real database of your choice, save a non-FIFO portfolio, reload it and show that the next sale still uses its original policy. Include the tie case from section 1. For a JPA test, flush and clear the persistence context before loading. Keep the existing checks for both databases passing. Running this full round trip against both databases is optional.

## 4. Optional: specific lot identification

`SPECIFIC_ID` is an additional immutable portfolio policy. A sale for that policy must include chosen lot IDs and quantities. FIFO, LIFO and HIFO requests must reject explicit selections rather than silently ignoring them.

No request returns lot IDs today, so the client cannot know them. Add one that lists the open lots of a holding. For a portfolio of another user it answers 404, like the other portfolio requests: add it to `PortfolioOwnershipTest` and `PortfolioOwnershipRestIntegrationTest`, which check this for every request.

Define and test unknown IDs, lots belonging to another holding, duplicate IDs, nonpositive quantities, quantities above a lot's remainder and a selection total that differs from the requested sale quantity. You choose the HTTP answers, in line with the [error table](../../api/ERRORS.md). Validate the whole plan before mutation. An exposed lot ID is not inherently a boundary violation; the aggregate must still enforce ownership and consistency.

This is an optional extension. Assess it separately from the mandatory three-policy work.

## 5. Optional: verify both existing persistence adapters

`main` already contains JPA/MySQL and MongoDB adapters, and section 3 has extended both mappings. In this part you prove that both keep the policy, and compare their save/reload behavior.

Choose one persistence profile at runtime: `jpa` or `mongodb`. Reuse the existing portfolio and transaction ports, keep technology-specific types in adapters and run the relevant shared contracts (for example `JpaPortfolioRepositoryContractTest` and `MongoPortfolioRepositoryContractTest`) with `./mvnw clean verify` (06); Docker must be running. If you add a test to `AbstractPortfolioPortContractTest`, override it in the JPA subclass, as that class does with the others. In this particular setup, removing the override of `createAndGetById_roundTrip` leaves `port()` without a test transaction and its `flush()` fails with `TransactionRequiredException`. Other Spring test arrangements can manage transactions differently. Domain tests remain independent of the selected storage technology.

Also explain the different concurrency mechanisms: JPA uses a locking portfolio lookup; MongoDB uses version checks and transactions, with bounded application retry. Passing the same round-trip contract does not prove identical locking behavior. See [the concurrency lessons](../../tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md).

## Submission and assessment

Submit a brief behavior specification, the implementation, focused domain tests, the mapping and reload evidence from section 3, and a short design decision. Identify any unsupported optional extension explicitly.

Assess correctness first, then responsibility placement, deterministic ordering, persistence fidelity, test quality and clarity. Optional work does not substitute for the mandatory behavior and should not penalize students who omit it. Course-specific grading weights remain with the instructor.

A good explanation can trace one sale from request to chosen lots and show which test would fail if the policy were ignored.

## References

- [Sell-stock walkthrough](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) and [architecture map](../../architecture/ARCHITECTURE-MAP.md).
- Eric Evans, *Domain-Driven Design*, 2003; Vaughn Vernon, *Implementing Domain-Driven Design*, 2013.
- Erich Gamma, Richard Helm, Ralph Johnson and John Vlissides, *Design Patterns*, 1994, for the Strategy pattern.

[The three labs](../LABS.md) · Previous: [Lab 1 · A new price provider](../lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) · Next: [Lab 3 · Watchlists and Market Sentinel](../lab-3-watchlists/LAB-3-WATCHLISTS.md)
