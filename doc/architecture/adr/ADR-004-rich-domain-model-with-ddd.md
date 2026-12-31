# ADR-004: Model the core business using Domain-Driven Design with a rich domain model

## Status

Accepted

## Context

The financial portfolio domain has non-trivial business rules: FIFO lot accounting, insufficient funds validation, positive quantity enforcement, cost basis calculation, and aggregate consistency between portfolios, holdings, and lots. These rules must be protected from scattering across services and adapters. A modeling approach is needed that keeps business logic co-located with the data it governs.

## Decision

Apply Domain-Driven Design (DDD) tactical patterns with a rich domain model:

- **Aggregate root:** `Portfolio` is the only entry point for business operations that coordinate cash and shares. The business methods of `Holding` and `Lot` (create, buy, sell, reduce) are package-private; the rebuild methods stay public for persistence, and ArchUnit rule 13 guards them.
- **Entities:** `Holding` and `Lot` have identity and lifecycle within their aggregate.
- **Value objects:** `Money`, `Price`, `ShareQuantity`, `Ticker`, `PortfolioId`, `HoldingId`, `LotId`, `SellResult`, `HoldingPerformance`, `StockPrice` are immutable records. Validation differs: `Money` permits negative values, `ShareQuantity.of(0)` is valid, and `SellResult`, `HoldingPerformance` and `StockPrice` have no checks of their own. The public `SellResult` constructor does not derive profit.
- **Domain service:** `HoldingPerformanceCalculator` encapsulates computation that spans aggregate and transaction data.
- **Domain exceptions:** Typed exceptions (`InsufficientFundsException`, `InvalidAmountException`, etc.) express business rule violations.
- **Application services:** Coordinate the workflow, including access checks and transaction boundaries. The aggregate decides how to consume lots and update cash.

The [layered teaching version](../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) applies the same modeling decision to the sale. Its JPA entities enforce the rules directly. We chose [ports and adapters](ADR-003-adopt-hexagonal-architecture.md) and a [framework-free domain](ADR-007-domain-module-zero-framework-dependencies.md) separately on `main`. Those choices explain the separate JPA classes and mappers here.

## Alternatives considered

- **Anemic domain model:** Keeping the rules in services would require every writer to use the right service. Here we want a sale to enforce FIFO even in a direct domain test.
- **[Transaction Script](https://martinfowler.com/eaaCatalog/transactionScript.html):** A procedure per operation can work well for simple workflows. In this example we want several operations to share rules about quantities, holdings and cash.
- **[Event sourcing](https://martinfowler.com/eaaDev/EventSourcing.html)** is a separate persistence decision. A rich model could rebuild state from a sequence of events. HexaStock persists current state and a history that omits details such as lot allocations.

## Consequences

**Positive:**
- Business rules (FIFO sell, funds validation, quantity checks) live inside the aggregate, making them testable without infrastructure.
- Package visibility restricts calls to the child entities’ business methods. Rule 13 limits direct use of the listed reconstruction operations to the portfolio domain and its persistence adapters.
- Value objects make units and selected constraints explicit; they do not prove every business invariant.
- The rich domain model is explicit about what operations are valid and what states are reachable.
- Domain tests verify business logic in isolation.

**Negative:**
- Using separate value types for prices, amounts and quantities adds classes to learn.
- Contributors must understand DDD patterns to contribute effectively.

## Repository evidence

- Where the classes live (since issue #50, see [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md)): `portfolio.domain` holds the Portfolio aggregate: `Portfolio`, `Holding`, `Lot`, their ids, `SellResult` and exceptions such as `InsufficientFundsException`; `portfolio.domain.transaction` holds the Transaction aggregate: the sealed `Transaction`, its four records, `TransactionId` and `TransactionType`; `portfolio.domain.reporting` holds the domain services `HoldingPerformanceCalculator` and `ValueHistoryCalculator` and their results; `shared.domain` holds `Money`, `Price`, `ShareQuantity`, `Ticker` and their exceptions, and `UserId`; `marketdata.domain` holds `StockPrice`; `identity.domain` holds `User` and `Session` ([ADR-019](ADR-019-users-in-their-own-feature.md)).
- `Portfolio.java`: Javadoc explicitly states "In DDD terms, this is an Aggregate Root"; methods `buy()`, `sell()`, `deposit()`, `withdraw()` enforce invariants
- `Holding.java`: Javadoc states "In DDD terms, this is an Entity"; `sell()` implements FIFO lot consumption and, like `buy()`, is package-private
- `Lot.java`: Javadoc states "In DDD terms, this is an Entity"
- `Money.java`, `Price.java`, `ShareQuantity.java`, `Ticker.java`: Javadoc states "In DDD terms, this is a Value Object"
- `HoldingPerformanceCalculator.java`: domain service with no infrastructure dependencies
- `CONTRIBUTING.md`: domain rules and application orchestration.
- `Money`, `Price` and `ShareQuantity` distinguish amounts, unit prices and counts.
- Encapsulation: `Holding.create`, `buy` and `sell`, and `Lot.create` and `reduce`, are package-private, so only code in `portfolio.domain` can call them; `AggregateRootOnlyTest` fails the build if one becomes public. `getHoldings()` and `getLots()` return unmodifiable copies. `addHolding`, `addLotFromPersistence` and the constructors that take an id stay public for the persistence mappers; ArchUnit rule 13 fails the build if production code outside `portfolio.domain` and `portfolio.adapter.out.persistence` calls them.
- Domain tests: `PortfolioTest.java`, `HoldingTest.java`, `LotTest.java`, `AggregateRootOnlyTest.java`, `MoneyTest.java`, `TickerTest.java`

## Relation to other specifications

- **Gherkin:** Behavioral scenarios (e.g. `sell-stocks.feature`) describe the business rules that the rich domain model enforces. The domain model is the *how*; Gherkin is the *what*.
- **OpenAPI:** The API contract operates at the HTTP boundary. The domain model sits behind the port interface. DTOs translate between API representations and domain objects.
- **PlantUML:** Domain model diagrams (`hexastock-domain-model.puml`, `domain-class-diagram.puml`) visualize the same aggregate/entity/value-object structure this ADR formalizes.
