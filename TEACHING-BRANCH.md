# The layered teaching branch

This branch, `teaching/lai-to-dsi-layered`, is HexaStock written in the **layered style you learned in the Internet Applications Laboratory course (IAL in English, LAI in Catalan)**. It shares its trading rules with [`main`](https://github.com/alfredorueda/HexaStock), which holds the **hexagonal** version and the book.

`main` has grown since: it also has users who sign in, the value of a portfolio day by day, past prices and a front end. This branch stops before them, so its requests need no access token. Compare what both have: portfolios, cash, purchases, sales, the history and the holdings.

**You can use Domain-Driven Design (DDD) with either architecture.** In both versions Alice sells shares through `Portfolio`, the aggregate root. The holding chooses the lots, each lot protects its remaining quantity and value objects such as `Money` express the result. Here the same objects that enforce those rules also carry the JPA mappings.

[Trace Alice’s sale in both versions](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md). Look for two things as you read. Who decides whether she can sell? Which interface does the service use to load her portfolio? Only the second answer changes.

## Same features, different inside

Both branches have the feature packages `portfolio` and `marketdata` under `io.github.alfredorueda.hexastock`, plus `shared`. Only the inside of each one changes. The third feature of `main`, `identity`, is for its users. The Spring setup package is the one exception: `bootstrap` on `main` becomes `configuration` here, the name IAL uses.

| On `main` (hexagonal) | Here (layered, as in IAL) |
|---|---|
| `adapter/in/web` | `web`: controllers and request records |
| `application/port/in` + `application/service` | `application`: services and response records |
| `domain` (plain Java) | `domain`: rich JPA entities and business exceptions |
| `application/port/out` + `adapter/out/persistence/jpa` and `.../mongodb` | `persistence`: Spring Data repositories |
| `marketdata/application/port/out` + `marketdata/adapter/out/provider` | `marketdata/infrastructure`: the price providers, shaped like IAL's `PaymentProvider` and `RestPaymentProvider`, in a package named like IAL's `account/infrastructure` |
| `bootstrap` | `configuration`, plus `@Service` on every service |

## Class by class

| On `main` | Here | What changed |
|---|---|---|
| [`PortfolioStockOperationsUseCase`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/in/PortfolioStockOperationsUseCase.java) + [`PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java) | [`portfolio.application.PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/PortfolioStockOperationsService.java) | No input port: the controller calls the service class. The other four use cases (cash, lifecycle, reporting, history) follow the same pattern. On `main` every method receives the user first. |
| [`PortfolioPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/PortfolioPort.java) + [`JpaPortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java) + [`PortfolioMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/PortfolioMapper.java) + [`PortfolioJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/PortfolioJpaEntity.java) + [`JpaPortfolioSpringDataRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/springdatarepository/JpaPortfolioSpringDataRepository.java) | [`portfolio.persistence.PortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/persistence/PortfolioRepository.java) | One Spring Data repository that works on the `Portfolio` entity itself. No port, no adapter, no mapper. |
| [`TransactionPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/TransactionPort.java) + [`JpaTransactionRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaTransactionRepository.java) + [`TransactionMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/TransactionMapper.java) + [`TransactionJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/TransactionJpaEntity.java) + [`JpaTransactionSpringDataRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/springdatarepository/JpaTransactionSpringDataRepository.java) | [`portfolio.persistence.TransactionRepository`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/persistence/TransactionRepository.java) | The same simplification for the history. |
| Domain [`Portfolio`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java) + `PortfolioJpaEntity` | One [`Portfolio`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java) JPA entity | The class with the rules is also the table mapping. |
| Domain [`Holding`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java) + [`HoldingJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/HoldingJpaEntity.java) + [`HoldingMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/HoldingMapper.java) | One [`Holding`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java) JPA entity | Same FIFO code, now with JPA annotations. |
| Domain [`Lot`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Lot.java) + [`LotJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/LotJpaEntity.java) + [`LotMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/LotMapper.java) | One [`Lot`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Lot.java) JPA entity | |
| [`Transaction`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/transaction/Transaction.java) (a sealed interface with four record types) + `TransactionJpaEntity` | One [`Transaction`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Transaction.java) entity with a [`TransactionType`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/TransactionType.java) column | One class, one table. Fields that do not apply to a deposit or a withdrawal stay empty. |
| [`PortfolioId`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioId.java), `HoldingId`, `LotId`, `TransactionId` | `String` ids (random UUIDs) | |
| `Money`, `Price`, `ShareQuantity`, `Ticker`, turned into `BigDecimal`, `int` and `String` by hand in the mappers | The same four classes, stored by [`MoneyConverter`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/shared/persistence/MoneyConverter.java) and its three siblings in `shared.persistence` | The value objects themselves did not change. |
| MongoDB adapter: 13 classes under `adapter/out/persistence/mongodb`, for example [`MongoPortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/mongodb/repository/MongoPortfolioRepository.java) | Nothing | This branch only uses MySQL. |
| [`PortfolioRestController`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioRestController.java) + `*DTO` records | [`portfolio.web.PortfolioController`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/web/PortfolioController.java) + `*Request` records in `web` + `*Response` records in `application` | Same endpoints and status codes. On `main` a portfolio has a name, and its owner is the signed-in user; here the request sends an `ownerName`. |
| [`GetStockPriceUseCase`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/application/port/in/GetStockPriceUseCase.java) + [`GetStockPriceService`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/application/service/GetStockPriceService.java) | [`marketdata.application.StockPriceService`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/marketdata/application/StockPriceService.java) | `portfolio` gets prices through this service. |
| [`StockPriceProviderPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/application/port/out/StockPriceProviderPort.java) + [`FinhubStockPriceAdapter`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/out/provider/FinhubStockPriceAdapter.java) and two more adapters | [`marketdata.infrastructure.StockPriceProvider`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/marketdata/infrastructure/StockPriceProvider.java) + [`FinhubStockPriceProvider`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/marketdata/infrastructure/FinhubStockPriceProvider.java) and two more providers | A plain interface with three implementations; a Spring profile picks one. |
| [`StockRestController`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/in/web/StockRestController.java) + [`StockPriceDTO`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/in/web/StockPriceDTO.java) | [`marketdata.web.StockPriceController`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/marketdata/web/StockPriceController.java) + [`StockPriceResponse`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/marketdata/application/StockPriceResponse.java) | |
| [`bootstrap.SpringAppConfig`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) builds every service by hand | `@Service` on every service + [`configuration.CacheConfiguration`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/configuration/CacheConfiguration.java) | Spring finds the services by component scan. |
| [`bootstrap.RetryOnWriteConflictAspect`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) | [`configuration.RetryOnWriteConflictAspect`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/configuration/RetryOnWriteConflictAspect.java) | New package, and it retries only pessimistic-lock failures (a deadlock or a lock timeout). `main` also retries optimistic-lock conflicts, which only its MongoDB adapter can raise. |
| [`HexagonalArchitectureTest`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/HexagonalArchitectureTest.java) | [`LayeredArchitectureTest`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/architecture/LayeredArchitectureTest.java), rules in [`ArchitectureRules`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) | See [How we know both branches agree](#how-we-know-both-branches-agree). |

## Where FIFO lives

In the same method on both branches: **`Holding.sell`** ([main](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java), [here](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java)). The service never touches a lot. It calls `portfolio.sell(...)`, and the portfolio hands the sale to the holding for that ticker, which takes shares from the oldest lot first.

The difference is how the lots arrive in order:

- **On `main`**, `Holding` is plain Java. When the mapper rebuilds a portfolio from the database, `Holding.addLotFromPersistence` inserts each lot in purchase-time order, preserving the adapter’s order for ties. The JPA adapter records the position in the holding. MongoDB keeps the array order.
- **Here**, `Holding` is the JPA entity. `@OrderBy("purchasedAt ASC, purchaseOrder ASC")` loads the oldest lots first. The holding assigns an increasing number to each purchase. That number settles ties even when a sale removed an earlier lot. `Holding.buy` and `Holding.sell` are package-private, so callers outside the domain package go through `Portfolio`.

Try `PortfolioRepositoryTest.sameTimePurchasesKeepTheirOrderAcrossSeparateSaves`. Both purchases have the same stored timestamp. Selling 12 still costs 1240 and leaves three shares at 120. The teaching database is recreated on startup. A retained schema needs a migration for the purchase order and the next number per holding. A timestamp alone cannot recover lost order.

Both HTTP adapters return 400 for fractional share quantities and for a missing or null cash amount. In each branch, REST tests check the balance and history after rejection. A portfolio UUID uses lowercase in both stores. Invalid provider quotes return 503. Both branches use up to 32 whole digits and two decimals for money.

## Who owns the transaction

The **application service** on both branches. One use case is one database transaction: if the price provider fails or a rule is broken, nothing is saved.

- **On `main`**, each portfolio service class carries Jakarta's `@Transactional` and has no Spring annotation. `SpringAppConfig` creates it as a bean, and that is when Spring adds the transaction.
- **Here**, each service is a `@Service` and each method carries Spring's `@Transactional` (with `readOnly = true` for queries). As in IAL, `spring.jpa.open-in-view=false`: once the service returns, a lazy collection such as `Portfolio.holdings` can no longer load, so the service builds the response records and a controller never touches an entity.

On both branches `@RetryOnWriteConflict` wraps the transaction from the outside, so every retry starts a fresh one.

## How the persistence call changes

Buying shares, shortened, on `main`:

```java
Portfolio portfolio = ownedPortfolios.load(user, portfolioId);     // port -> adapter: lock the row, map entity -> domain
Price price = getStockPriceUseCase.getPrice(ticker).price();
portfolio.buy(ticker, quantity, price);
portfolioPort.savePortfolio(portfolio);                            // adapter: map domain -> entity, save
transactionPort.save(Transaction.createPurchase(portfolioId, ticker, quantity, price));
```

The same use case here:

```java
Portfolio portfolio = portfolios.findByIdForUpdate(portfolioId)    // the entity itself, row locked
        .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
Price price = stockPriceService.getPrice(ticker).price();
portfolio.buy(ticker, quantity, price);
// no save: JPA saw the entity change and writes it at commit (dirty checking)
transactions.save(Transaction.createPurchase(portfolioId, ticker, quantity, price));
```

Three things changed:

1. **Load.** On `main` the port returns a new domain object that the mapper copied from the JPA entity. Here the repository returns the entity, and the entity *is* the domain object.
2. **Lock.** On `main` the lock is hidden inside the JPA adapter, which locks the row on every load by id, even for a read. Here the service chooses: `findByIdForUpdate` before a change, plain `findById` for a read.
3. **Save.** On `main` the service must call `savePortfolio`, which maps everything back. Here there is no save call for a portfolio that was loaded in the transaction. New rows (a new portfolio, a history line) are still saved explicitly on both branches.

## What you lose and what you gain

These trade-offs follow from the way we map the two models in HexaStock. You could also separate persistence classes in a layered application.

**What takes more work here**

- **Changing databases.** On `main` a profile selects an existing MongoDB adapter behind the same port. Here the service uses Spring Data JPA directly. Moving to MongoDB would require a new persistence implementation and changes to how the service accesses it. The FIFO calculation can stay in `Holding`.
- **Compiling without a persistence library.** The mapped classes import JPA annotations and some use Hibernate’s `@BatchSize`. The domain tests still run without starting Hibernate, Spring or a database. The protected no-argument constructors support JPA. The use of string identifiers and a single transaction class are separate design choices.

**What gets simpler here**

- **Fewer classes.** 58 production classes here. When both branches did exactly the same, `main` had 94 (81 without the MongoDB adapter). Storing portfolios and their history in MySQL takes 6 classes here (2 repositories and 4 converters), against 14 on `main` (2 ports, 2 adapters, 4 mappers, 4 JPA entities and 2 Spring Data repositories).
- **One class per entity.** There is no second portfolio model to keep in sync. JPA annotations and converters describe how to store its fields.
- **A shape you already know.** It is the IAL structure, so you can focus on the business rules first.

## How we know both branches agree

- **Start with the model.** Run `./mvnw test -Dtest=PortfolioTest,AggregateRootOnlyTest` on either branch. [PortfolioTest](src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java) checks the cost and remaining lot after selling 12 of 15 shares. Trying to sell 16 leaves cash and both lots untouched, even without a database transaction. A purchase that would exceed the share count limit also leaves the holding and cash unchanged. [AggregateRootOnlyTest](src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/AggregateRootOnlyTest.java) checks that the operations on holdings and lots stay package-private.
- **Shared trading scenarios.** The 39 REST scenarios here were written for `main` before it had users, and `main` still runs them, now with a signed-in user and a portfolio name. The assertions about money and shares are the same. What else changed is the package line, the Spring profiles (no `jpa`) and the fixed-price test provider of the trading test: it implements `StockPriceProvider`, it is called `FixedPriceStockPriceProvider` (`FixedPriceStockPriceAdapter` on `main`), and its comments say "provider" and explain the swap without hexagonal terms. Compare [`PortfolioTradingRestIntegrationTest` on main](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioTradingRestIntegrationTest.java) with [the one here](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/portfolio/web/PortfolioTradingRestIntegrationTest.java). The same goes for the lifecycle, error-handling, transaction-history and stock-price tests.
- **Architecture rules for each style.** `main` keeps its hexagonal ArchUnit rules. Here rule 5 allows JPA and Hibernate mapping annotations and their enum values in the domain while rejecting `EntityManager`. The rules also check that dependencies only go down (`web` → `application` → `persistence`, all of them → `domain`), that `portfolio` uses only `marketdata`'s `application` and `domain`, that only the price providers call Finnhub or Alpha Vantage, and that `marketdata` never uses `portfolio`.

## The book describes `main`

The book describes the hexagonal version on `main`. It is published from `main` on [GitBook](https://alfredo-rueda-unsain.gitbook.io/alfredo-rueda-unsain-docs). Read it there or on `main`: the copy under `doc/` on this branch is not kept up to date. The chapter [From IAL to ISD](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/LAI-TO-DSI.md) (ISD: Information Systems Design) tells the same story from the hexagonal side.
