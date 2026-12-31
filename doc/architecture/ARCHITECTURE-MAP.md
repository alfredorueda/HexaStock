# Architecture map: features first, a hexagon inside

**Prerequisite:** the [vocabulary](../tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) of portfolio, holding and lot. **Outcome:** you can find any class of a sale and name the rule that keeps it there.

## 1. First level: features

Open `src/main/java/io/github/alfredorueda/hexastock`. The folders are business capabilities, not technologies.

![Top-level packages: bootstrap wires identity, portfolio and marketdata; portfolio uses marketdata only through GetStockPriceUseCase and GetClosingPricesUseCase; the three features use shared](../../.gitbook/assets/feature-first-overview.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/feature-first-overview.svg)

| Package | What lives there |
|---|---|
| `portfolio` | Portfolios, cash, buying and selling, transaction history, reports of holdings and of value over time |
| `marketdata` | Stock prices from Finnhub, Alpha Vantage or a demonstration provider |
| `identity` | User accounts, sessions, and the tokens that prove who is calling |
| `shared` | Values such as `Money`, `Price`, `ShareQuantity`, `Ticker` and `UserId`, shared exceptions and the `RetryOnWriteConflict` annotation |
| `bootstrap` | The composition root: creates services, plugs in adapters and configures security |

**Is `shared` a DDD Shared Kernel?** A package name alone cannot tell you. In [Evans’s Shared Kernel pattern](https://www.domainlanguage.com/wp-content/uploads/2016/05/DDD_Reference_2015-03.pdf#page=38), teams agree on a small part of their models to maintain together and coordinate changes to it. Here `shared` names a Java package. Likewise, a feature package does not by itself establish a bounded context.

Everything is **one Maven module**: one `pom.xml`, one `src` folder. [ADR-017](adr/ADR-017-feature-first-packages-in-one-maven-module.md) explains why.

## 2. Second level: a hexagon inside each feature

![Inside portfolio: the web adapter calls port.in; the service implements port.in, uses the domain and calls port.out; the persistence adapter implements port.out](../../.gitbook/assets/hexagon-inside-a-feature.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/hexagon-inside-a-feature.svg)

```text
portfolio/
├── domain/                     Portfolio aggregate: Portfolio, Holding, Lot ...   (plain Java)
│   ├── transaction/            Transaction aggregate: the sealed Transaction and its records
│   └── reporting/              domain services: HoldingPerformanceCalculator, ValueHistoryCalculator
├── application/
│   ├── port/in/                use cases the outside world can call
│   ├── port/out/               what the core needs: PortfolioPort, TransactionPort
│   ├── service/                the use-case implementations
│   └── exception/              PortfolioNotFoundException
└── adapter/
    ├── in/web/                 REST controller, DTOs, error mapping
    └── out/persistence/        jpa/ (MySQL)  and  mongodb/
```

`marketdata` has the same shape: `domain`, `application.port.in` (`GetStockPriceUseCase`, `GetClosingPricesUseCase`), `application.port.out` (`StockPriceProviderPort`, `ClosingPriceProviderPort`), `application.service`, `adapter.in.web` and `adapter.out.provider`.

`identity` too: `domain` (`User`, `Session`), use cases `RegistrationUseCase` and `SessionUseCase`, and outbound adapters for persistence and for security (password hashes and tokens). [ADR-019](adr/ADR-019-users-in-their-own-feature.md) explains why users are a feature of their own.

Tests mirror these folders under `src/test/java`, so `PortfolioTest` sits in `portfolio/domain`.

## 3. Follow one sale

1. `PortfolioRestController` (adapter.in.web) receives `POST /api/portfolios/{id}/sales` from a [signed-in user](../frontend/02-SIGNING-IN.md).
2. It calls `PortfolioStockOperationsUseCase` (port.in).
3. `PortfolioStockOperationsService` (service) loads the user's portfolio (`PortfolioPort`), asks market data for the price (`GetStockPriceUseCase`) and calls `Portfolio.sell(...)`.
4. `Holding.sell(...)` applies FIFO in the domain.
5. The service saves the portfolio and a `SaleTransaction` through `PortfolioPort` and `TransactionPort`.
6. At startup, `bootstrap` plugged in the JPA or MongoDB adapter for the active profile.

Details: [sell-stock tutorial](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md).

## 4. The rules that keep it this way

On your first pass, focus on rule 5. Which interface does the controller call when Alice sells her shares?

A reference to a public type can **still compile** even when an ArchUnit test will fail the build ([why](../learning/LESSON-GUARD-THE-BOUNDARIES.md)). An import that the code never uses leaves no trace in the compiled class, so the rules do not see it: to watch a rule fail, use the type, for example in a field. Run them alone:

```bash
./mvnw test -Dgroups=architecture
```

**Inside every feature** (`HexagonalArchitectureTest`):

![Rules 1–7 as allowed and forbidden arrows](../../.gitbook/assets/arch-rules-inside-a-feature.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-rules-inside-a-feature.svg)

1. The domain is plain Java.
2. The domain does not know the application, adapters or bootstrap.
3. The application layer uses only Java, domain and application code, plus `jakarta.transaction` for `@Transactional`.
4. The application layer does not know adapters or bootstrap.
5. Inbound adapters call use cases (`port.in`), never services, `port.out` or outbound adapters.
6. Classes in `adapter.out` cannot depend on classes in `adapter.in`, `application.port.in` or `application.service`. This check does not require each class to implement a port. Rule 6b checks dependencies between outbound adapter packages. For example, JPA never uses MongoDB, and persistence never uses security. The rule compares packages: it does not see one price provider that uses another inside the `provider` package.
7. Nothing depends on bootstrap.

**Between features** (`FeatureBoundariesTest`):

![Rules 8–11 as allowed and forbidden arrows](../../.gitbook/assets/arch-rules-between-features.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-rules-between-features.svg)

8. `marketdata` does not depend on `portfolio`.
9. A feature uses another feature only through its public contract: `application.port.in` and `domain`.
10. Inside a feature, only the application layer uses other features; domain and adapters never do.
11. `shared` depends on no feature and not on `bootstrap`. 11b: no cycles between the features, `shared` and `bootstrap`.

A new feature such as `watchlist` is checked automatically: rules 9 and 10 spot features by their layers. Rules only look under `io.github.alfredorueda.hexastock`, so Spring Data's `org.springframework.data.domain` is not a HexaStock `domain`.

**Coverage** (`ArchitectureCoverageTest`):

12. Every production class lives in a known layer (sub-packages are fine), and every expected layer still has classes, so a renamed folder cannot quietly switch a rule off. New features or layers must be added to the rule on purpose. Only exception: `HexaStockApplication`, the Spring Boot entry point in the root package.

**The Portfolio aggregate** (`HexagonalArchitectureTest`):

13. Reconstruction has a narrower set of callers than Java visibility alone allows. `Portfolio.addHolding`, `Holding.addLotFromPersistence` and the constructors that take an id skip the business rules: `addLotFromPersistence` adds shares without taking any cash. Only production code in `portfolio.domain` and `portfolio.adapter.out.persistence` may call them; tests may build portfolios with them.

The compiler guards buying and selling. `Holding.create`, `buy` and `sell`, and `Lot.create` and `reduce`, are package-private, so only classes in the `portfolio.domain` package itself can call them. `AggregateRootOnlyTest` fails the build if one becomes public. So every business change goes through `Portfolio`.

**Private portfolios** (`HexagonalArchitectureTest`):

14. Every method of a portfolio use case takes the signed-in user, a `UserId`, as its first parameter. A use case that does not know who is asking could show a portfolio to anyone.

`ArchitectureRulesCatchViolationsTest` runs rules 1, 3, 5, 6b, 8, 9, 10, 11, 13 and 14 against deliberately broken classes in `architecture/forbidden`, proving they fail.

## Checkpoint

A classmate adds another price provider. In which package does the class go, and which interface does it implement? Then: why may `PortfolioStockOperationsService` call `GetStockPriceUseCase` but not `FinhubStockPriceAdapter`? Which rule fails if it tries?

<details>

<summary>Check your answer</summary>

In `marketdata/adapter/out/provider`, implementing `StockPriceProviderPort`. The portfolio service may only use market data's public contract. Calling the adapter breaks rules 9, 3 and 4 (the application layer must not know adapters).

</details>

**Source:** [pom.xml](https://github.com/alfredorueda/HexaStock/blob/main/pom.xml), [wiring](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java), [architecture rules](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java).

Next: [runtime and verification](RUNTIME-AND-VERIFICATION.md).
