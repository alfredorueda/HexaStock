# Architecture map: features first, a hexagon inside

**Prerequisite:** the [vocabulary](../tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) of portfolio, holding and lot. **Outcome:** you can find any class of a sale and name the rule that keeps it there.

## 1. First level: features

Open `src/main/java/io/github/alfredorueda/hexastock`. The folders are business capabilities, not technologies.

![Top-level packages: bootstrap wires portfolio and marketdata; portfolio uses marketdata only through GetStockPriceUseCase; both use shared](../../.gitbook/assets/feature-first-overview.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/feature-first-overview.svg)

| Package | What lives there |
|---|---|
| `portfolio` | Portfolios, cash, buying and selling, transaction history, holdings performance |
| `marketdata` | Stock quotes from Finnhub, Alpha Vantage or a mock |
| `shared` | Small values any feature can use: `Money`, `Price`, `ShareQuantity`, `Ticker` |
| `bootstrap` | The composition root: creates the services and plugs in the adapters |

Everything is **one Maven module**: one `pom.xml`, one `src` folder. [ADR-017](adr/ADR-017-feature-first-packages-in-one-maven-module.md) explains why.

## 2. Second level: a hexagon inside each feature

![Inside portfolio: the web adapter calls port.in; the service implements port.in, uses the domain and calls port.out; the persistence adapter implements port.out](../../.gitbook/assets/hexagon-inside-a-feature.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/hexagon-inside-a-feature.svg)

```text
portfolio/
├── domain/                     Portfolio, Holding, Lot, Transaction ...   (plain Java)
├── application/
│   ├── port/in/                use cases the outside world can call
│   ├── port/out/               what the core needs: PortfolioPort, TransactionPort
│   ├── service/                the use-case implementations
│   └── exception/              PortfolioNotFoundException
└── adapter/
    ├── in/web/                 REST controller, DTOs, error mapping
    └── out/persistence/        jpa/ (MySQL)  and  mongodb/
```

`marketdata` has the same shape: `domain`, `application.port.in` (`GetStockPriceUseCase`), `application.port.out` (`StockPriceProviderPort`), `application.service`, `adapter.in.web` and `adapter.out.provider`.

Tests mirror the same folders under `src/test/java`, so `PortfolioTest` sits in `portfolio/domain`.

## 3. Follow one sale

1. `PortfolioRestController` (adapter.in.web) receives `POST /api/portfolios/{id}/sales`.
2. It calls `PortfolioStockOperationsUseCase` (port.in).
3. `PortfolioStockOperationsService` (service) loads the portfolio (`PortfolioPort`), asks market data for the price (`GetStockPriceUseCase`) and calls `Portfolio.sell(...)`.
4. `Holding.sell(...)` applies FIFO in the domain.
5. The service saves the portfolio and a `SaleTransaction` through `PortfolioPort` and `TransactionPort`.
6. At startup, `bootstrap` plugged in the JPA or MongoDB adapter chosen by the active profile.

Details are in the [sell-stock tutorial](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md).

## 4. The rules that keep it this way

A wrong import **still compiles**; these ArchUnit tests fail the build instead ([why](../learning/LESSON-GUARD-THE-BOUNDARIES.md)). Run them alone with:

```bash
./mvnw test -Dgroups=architecture
```

**Inside every feature** (`HexagonalArchitectureTest`):

1. The domain is plain Java.
2. The domain does not know the application, the adapters or bootstrap.
3. The application layer uses only Java, domain and application code. Its one framework import is `jakarta.transaction`, for `@Transactional`.
4. The application layer does not know adapters or bootstrap.
5. Inbound adapters call use cases (`port.in`), never services, `port.out` or outbound adapters.
6. Outbound adapters only implement ports; they never call inbound adapters, use cases or services. Rule 6b: outbound adapters do not use each other, so the JPA adapter never uses the MongoDB one.
7. Nothing depends on bootstrap.

**Between features** (`FeatureBoundariesTest`):

8. `marketdata` does not depend on `portfolio`.
9. A feature uses another feature only through its public contract: `application.port.in` and `domain`. So `portfolio` asks for prices through `GetStockPriceUseCase`.
10. Inside a feature, only the application layer uses other features; the domain and the adapters never do.
11. `shared` depends on no feature and not on `bootstrap`. Rule 11b: no cycles between `portfolio`, `marketdata`, `shared` and `bootstrap`.

Rules 9 and 10 recognise a feature by its layers, so a new feature (for example `watchlist`) is checked automatically. Every rule starts at `io.github.alfredorueda.hexastock`, so a library package such as Spring Data's `org.springframework.data.domain` never counts as a HexaStock `domain`.

**Coverage** (`ArchitectureCoverageTest`):

12. Every production class lives in a known layer (sub-packages are fine), and every expected layer still has classes, so a renamed folder cannot quietly switch a rule off. A new feature or layer must be added to the rule on purpose. The one exception is `HexaStockApplication`, the Spring Boot entry point, which sits in the root package.

`ArchitectureRulesCatchViolationsTest` runs rules 1, 3, 5, 6b, 8, 9, 10 and 11 against deliberately broken test classes in `architecture/forbidden` to prove they fail when they should.

## Checkpoint

A classmate adds a new quote provider. In which package does the class go, and which interface does it implement? Then: why may `PortfolioStockOperationsService` call `GetStockPriceUseCase` but not `FinhubStockPriceAdapter`? Which rule fails if it tries?

**Answer:** in `marketdata/adapter/out/provider`, implementing `StockPriceProviderPort`. The portfolio service may only use market data's public contract. Calling the adapter breaks rule 9, and also rules 3 and 4 (the application layer must not know adapters).

**Source:** [pom.xml](https://github.com/alfredorueda/HexaStock/blob/main/pom.xml), [wiring](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java), [architecture rules](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java).

Next: [runtime and verification](RUNTIME-AND-VERIFICATION.md).
