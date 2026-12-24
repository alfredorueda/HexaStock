# Architecture learning program

This program uses HexaStock to teach how business rules, application use cases and infrastructure work together. It is suitable for a university sequence or an engineering workshop; session length can be adapted to participants' prior Java and testing experience.

## Prerequisites and first success

Know Java methods, interfaces, collections and basic assertions. Start with [the beginner route](../learning/START-HERE.md), which explains the vocabulary and runs domain tests without a database. Introduce feature packages, HTTP and transactions only when the corresponding session needs them.

Use `main` as the reference implementation. Carry out student changes in a personal fork or teaching copy, following the course's submission rules. Existing JPA and MongoDB adapters are examples to study, not unfinished features to introduce again.

The code is one Maven module (Java 25, Spring Boot 4), organized by feature first (`portfolio`, `marketdata`, `identity`) with a hexagon inside each feature. See the [architecture map](ARCHITECTURE-MAP.md); students coming from the Internet Applications Laboratory course (IAL in English, LAI in Catalan) can start with [From IAL to ISD](LAI-TO-DSI.md) (ISD: Information Systems Design).

## Session sequence

| Session | Activity | Evidence to submit |
|---|---|---|
| 1. Describe a rule | Work through a FIFO sale on paper | Quantities, cost basis, proceeds and profit with calculations |
| 2. Test the rule | Follow [the domain lessons](../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) | A focused test and an explanation of its assertions |
| 3. Trace a use case | Follow [the HTTP and service stages](../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | A dependency map distinguishing calls from source dependencies |
| 4. Compare persistence | Inspect the two port implementations and shared contract tests | One shared behavior and one adapter-specific concurrency mechanism |
| 5. Extend behavior | Pick one extension, A to E, below | Scenarios, a small implementation, relevant tests and a short ADR |
| 6. Review a trade-off | Measure or analyze reporting behavior | An explicit assumption, observed evidence and a justified design choice |

The course has [three labs](../labs/LABS.md). Lab 1 is extension A and Lab 2 is extension C. Lab 3, [Watchlists and Market Sentinel](../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md), is the main team lab of the first part of the course: teams of 4 build it over two to three weeks. See extension E. The optional [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) give students more practice between sessions.

Finish each session by explaining the result to another reader. If the learner cannot explain why a test fails, adding another architectural pattern is unlikely to help.

## Extension choices

![Where extensions A to E land: a quote provider (Lab 1) and the watchlist (Lab 3) near market data; storage adapters, lot selection (Lab 2) and a new inbound adapter inside portfolio](../../.gitbook/assets/arch-extension-map.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-extension-map.svg)

### A. Add a quote provider (Lab 1)

Implement `StockPriceProviderPort` for a new provider or a deterministic local fixture, in `marketdata/adapter/out/provider`. Specify ticker mapping, error handling, freshness and test behavior before changing configuration. [Lab 1 · A new price provider](../labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) asks for a real provider; HTTP stubs only test it. The local fixture is the lighter variant.

**Acceptance evidence:** existing business rules still pass; adapter-specific response and failure mappings are verified; the domain does not import the provider client; `./mvnw test -Dgroups=architecture` passes.

### B. Compare storage adapters

JPA/MySQL and MongoDB already exist. Trace one shared contract test through both, then explain why locking and version conflict detection need separate tests. See [the concurrency route](../tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md).

**Acceptance evidence:** identify the transaction boundary, a real concurrency failure and the retry behavior. Do not claim that interchangeable interfaces make all operational semantics identical.

### C. Extend lot selection (Lab 2)

This is [Lab 2 · Lot selection policies](../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md): specify a policy other than FIFO. State which policies the lab supports and retain the baseline behavior by default.

**Acceptance evidence:** deterministic ordering, partial-lot arithmetic, insufficient-quantity rejection and a justified home for the policy. This is an educational accounting lab, not tax guidance.

### D. Add another inbound interface

As an advanced optional task, design a gRPC or command-line adapter calling an existing input port, in a new package such as `portfolio/adapter/in/grpc`. No such adapter is implemented in the baseline. A new layer package must be added to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`.

**Acceptance evidence:** transport mapping, error semantics, how the adapter learns the `UserId` that every portfolio use case asks for, and unchanged domain tests. A new transport must not copy FIFO into its handler.

### E. Build watchlists (Lab 3), or explore reporting projections

[Lab 3 · Watchlists and Market Sentinel](../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md) is the main software architecture team lab of the first part of the course: a required core (R1 to R8) plus optional parts (O1 to O4). `main` does not contain the feature; each team builds it. [Reporting lessons](../tutorial/portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md) begin with current behavior and then explore query alternatives.

**Acceptance evidence:** for watchlists, the required core and the hand-in described in the [team plan](../labs/lab-3-watchlists/TEAM-PLAN-AND-HAND-IN.md). A watchlist is a new feature package (`watchlist/`), so add it to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`; rules 9 and 10 check it automatically. For reporting, distinguish implemented behavior from the proposal, state a measurable requirement, and analyze consistency and recovery before adding asynchronous processing.

## A repeatable engineering workflow

1. State a behavior with concrete inputs, outputs and failures.
2. Identify the responsible domain operation and affected ports.
3. Write or refine tests that could detect an incorrect implementation.
4. Implement a small change and run the checks appropriate to its scope.
5. Review the diff, update the relevant contract and record any trade-off.

Feature files, OpenAPI and diagrams are maintained documents. They do not automatically enforce alignment with code. `@SpecificationRef` links tests to scenarios; assertions and actual execution establish what was checked. See [testing strategy](../tutorial/TESTING-STRATEGY.md) and [CI guidance](../../CI_DISCIPLINE_WALKTHROUGH.md).

## Assessment rubric

| Criterion | Evidence of understanding |
|---|---|
| Behavior | Calculates an example and names the rejected states |
| Design | Places rules and infrastructure responsibilities deliberately |
| Verification | Selects tests that exercise the claimed guarantee |
| Communication | Uses precise vocabulary and makes assumptions visible |
| Trade-offs | Explains a cost as well as a benefit; avoids unsupported performance claims |

Students can use development tools according to their course rules. Responsibility for explaining the design and validating the submitted result remains with the participant.

## Reference material

[Technical architecture](TECHNICAL-ARCHITECTURE-SPECIFICATION.md), [architecture comparison](DDD-HEXAGONAL-ONION-CLEAN-COMPARATIVE-STUDY.md), [API reference](../stock-portfolio-api-specification.md), [contribution checks](https://github.com/alfredorueda/HexaStock/blob/main/CONTRIBUTING.md), and [decision records](adr/README.md).
