# HexaStock Project Overview

**Goal:** locate a business rule, a use case and an adapter in the repository.

**Prerequisite:** basic Java interfaces. **Reading time:** about 8 minutes.

## Begin with a portfolio

A portfolio has cash and shares. Buying shares reduces cash and creates a purchase lot. Selling shares increases cash and consumes lots in purchase order. This First In, First Out (FIFO) rule determines the cost basis used to calculate profit.

* **Implemented:** portfolio creation and lookup, deposits, withdrawals, purchases, sales, transaction history, and reports on holdings and on the value of a portfolio over time. Quotes come from external providers or a demonstration adapter; a cached quote is not guaranteed to be a live exchange price.
* **Users:** each person [signs in](../../frontend/02-SIGNING-IN.md) and sees only their own portfolios.
* **Front end:** a [React application](../../frontend/FRONTEND.md) shows the use cases at work in the browser.
* **Not in the baseline:** fees and watchlists. You build watchlists in [Lab 3](../../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md).

## Three questions organize the design

![Domain inside application inside adapters, each answering one question](../../../.gitbook/assets/three-questions-three-places.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/three-questions-three-places.svg)

1. **What must always be true?** The domain model enforces business rules, such as not selling more shares than are available.
2. **What must happen to complete a request?** An application service obtains data, invokes the domain and coordinates persistence.
3. **How does the application communicate with a technology?** Adapters translate HTTP, database and price-provider representations.

Domain-Driven Design (DDD) helps name and model the business concepts. Hexagonal architecture separates the application from external technologies through interfaces called *ports*. They address different questions and can be studied separately.

## Features first, a hexagon inside

The code is one Maven module. Under `io.github.alfredorueda.hexastock`, the first-level packages are business features (`portfolio`, `marketdata`, `identity`), plus `shared` and `bootstrap`. Each feature has a small hexagon inside.

![Identity and portfolio use storage adapters. Portfolio also gets quotes through the public market data contract.](../../../.gitbook/assets/read-hexastock-at-a-glance.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/hexastock-at-a-glance.svg)

| Package | Responsibility | Start by locating |
|---|---|---|
| `portfolio.domain` | Business objects and rules | `Portfolio`, `Holding`, `Lot` |
| `portfolio.application` | Use cases and ports | `PortfolioStockOperationsService`, `PortfolioPort` |
| `portfolio.adapter.in.web` | HTTP translation | `PortfolioRestController` |
| `portfolio.adapter.out.persistence.jpa` | MySQL persistence | `JpaPortfolioRepository` |
| `portfolio.adapter.out.persistence.mongodb` | MongoDB persistence | `MongoPortfolioRepository` |
| `marketdata` | Stock quotes and closing prices: use cases and the provider adapters | `GetStockPriceUseCase`, `FinhubStockPriceAdapter` |
| `identity` | Users: register, sign in and sessions | `SessionUseCase`, `User`, `AuthRestController` |
| `shared.domain` | Small values the features use | `Money`, `Price`, `ShareQuantity`, `Ticker`, `UserId` |
| `bootstrap` | Wiring, security and cross-cutting configuration | `SpringAppConfig`, `SecurityConfig` |

`HexaStockApplication`, the startup class, sits in the root package. The [architecture map](../../architecture/ARCHITECTURE-MAP.md) shows the full layout. Coming from the Internet Applications Laboratory course (IAL in English, LAI in Catalan)? Read [From IAL to ISD](../../architecture/LAI-TO-DSI.md) (ISD: Information Systems Design).

The domain packages use plain Java only (the JDK and other domain classes), not Spring or database APIs. Application services use Jakarta transaction annotations and application-owned ports. Bootstrap connects those interfaces to concrete adapters.

Choose `jpa` or `mongodb` at startup. Both adapters implement the same persistence ports.

{% hint style="warning" %}

**Same port, different behavior.** The concurrency mechanisms differ: JPA uses pessimistic write locking; MongoDB combines version checks, transactions and retries. Interchangeable interfaces do not make database behavior identical.

{% endhint %}

## Follow one request

For `POST /api/portfolios/{id}/sales`:

1. The REST controller converts the request into domain value objects.
2. The application service loads the user's portfolio through the `PortfolioPort` outbound port and asks the `marketdata` feature for a quote through `GetStockPriceUseCase`.
3. `Portfolio.sell` checks the command and delegates lot consumption to `Holding.sell`.
4. The service saves the updated portfolio and records a sale transaction.
5. The REST adapter returns proceeds, cost basis and profit.

An inbound port describes what a caller can ask the application to do. An outbound port describes a capability the application needs. The application calls an outbound interface at runtime, while the concrete adapter depends on that interface in source code. This distinction is the basis of dependency inversion.

See [Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md) for the dependency map and [Stage 5](SELL-STOCK-05-ORCHESTRATION.md) for the service.

## Understand the aggregate boundary

`Portfolio` is the aggregate root: every business update enters through it. `Holding` and `Lot` are child entities inside its consistency boundary, not independent aggregates. Transaction records are stored separately and associated by portfolio ID.

The domain classes live in six packages:

| Package | Concepts |
|---|---|
| `portfolio.domain` | The Portfolio aggregate: portfolio, holdings, lots and sale results |
| `portfolio.domain.transaction` | The Transaction aggregate: financial transaction records and their identifiers |
| `portfolio.domain.reporting` | Domain services that compute holding performance and the value of a portfolio day by day |
| `marketdata.domain` | Stock prices returned by the market provider |
| `identity.domain` | Users and their sessions |
| `shared.domain` | Value objects for money, unit price, share quantity, ticker and user id |

The build keeps business changes in `Portfolio`. `Holding.buy`, `Holding.sell` and `Lot.reduce` are package-private, so only classes in `portfolio.domain` itself, not its sub-packages, can call them; a service that calls `holding.sell(...)` does not compile ([Stage 3](SELL-STOCK-03-FIFO.md#let-the-compiler-guard-the-root)). `getHoldings()` and `getLots()` return copies, so a caller cannot add or remove a holding or a lot through the list. Rebuilding a stored portfolio uses a few public methods, such as `addHolding` and `addLotFromPersistence`, because the mappers live in the persistence adapters. ArchUnit rule 13 lets only those adapters call them.

## What the structure does and does not guarantee

All code shares one Maven module, so a wrong import still compiles. ArchUnit rules check package dependencies, that every class sits in a known package, and that only the persistence adapters rebuild a portfolio. They run with the tests and fail the build if one is broken; `./mvnw test -Dgroups=architecture` runs only them. They do not prove business correctness. They check only the dependencies they name (rule 6b, for example, keeps the JPA and MongoDB adapters apart), and they cannot see reflection, class names in strings or compile-time constants.

The three features are parts of one application, not microservices. `portfolio` asks `marketdata` for prices only through its use cases, such as `GetStockPriceUseCase`. Until issue #50 the same code was split into seven Maven modules, one per technical layer; [ADR-017](../../architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md) explains the change.

## Check your understanding

A new quote provider becomes available. Which code should change?

<details>

<summary>Check your answer</summary>

Add a class in `marketdata.adapter.out.provider` that implements `StockPriceProviderPort`, switched on by its own Spring profile. The FIFO rule in `Holding` should remain unchanged because selecting purchase lots does not depend on the provider's HTTP protocol.

</details>

Continue with the [domain vocabulary](UBIQUITOUS-LANGUAGE.md) or [the staged sale tutorial](SELL-STOCK-TUTORIAL.md).

## References

* Cockburn, Alistair. "Hexagonal Architecture (Ports and Adapters)." _alistair.cockburn.us_, 2005. <https://alistair.cockburn.us/hexagonal-architecture/>
* Evans, Eric. _Domain-Driven Design: Tackling Complexity in the Heart of Software._ Addison-Wesley, 2003.
* Martin, Robert C. _Clean Architecture: A Craftsman's Guide to Software Structure and Design._ Prentice Hall, 2017.
* Vernon, Vaughn. _Implementing Domain-Driven Design._ Addison-Wesley, 2013.

***

_Return to the_ [_Sell Stock Deep Dive_](SELL-STOCK-TUTORIAL.md) _or the_ [_book home page_](../../BOOK-HOME.md)_._
