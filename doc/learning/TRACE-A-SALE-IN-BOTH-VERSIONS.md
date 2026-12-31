---
description: Test the same sale in two rich domain models, remove persistence libraries and decide when ports and adapters earn their cost.
---

# Trace a sale through both versions

**If both versions can test a sale without a database, why introduce ports and adapters?** Imagine the team has to support a second database while you change the rules for selling shares. Which parts of the code could you keep? Which tests would still tell you something useful?

Follow Alice’s sale, [run the experiment](#try-the-sale-without-a-database) or [jump to the design decision](#when-is-hexagonal-architecture-worth-it).

**Optional.** Best after [Sell stage 6](../tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md) or Exercise 3 of the [sell stocks kata](../extra-exercises/coding/sell-stocks-kata/README.md). **Prerequisite:** [From IAL to ISD](../architecture/LAI-TO-DSI.md) (ISD: Information Systems Design). **Outcome:** you can explain who makes the decision, who stores the result and which dependencies you would accept.

HexaStock exists twice. Branch `main` is hexagonal. Branch [`teaching/lai-to-dsi-layered`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md) is layered, as in the Internet Applications Laboratory course (IAL in English, LAI in Catalan). Both apply FIFO to the same example. Only `main` has [users who sign in](../frontend/02-SIGNING-IN.md).

We follow one request on each branch: Alice sells 12 AAPL at 150.00. She holds lot 1 (10 at 100.00) and lot 2 (5 at 120.00).

**Both architectures support Domain-Driven Design (DDD).** Both versions use the same tactical DDD patterns for this sale. `Portfolio` is the entry point for changing cash and shares (the **aggregate root**). `Holding` and `Lot` are entities with their own rules. Values such as `Money` and `ShareQuantity` keep amounts and share counts distinct.

A **rich domain model** puts decisions like “Can Alice sell this many shares?” in the objects that own the data. In an **anemic model**, the objects hold data and the services make those decisions. Either can happen with layers or with ports and adapters. Compare step 3 with step 4. Which decision belongs to the domain, and which one depends on persistence?

## The picture

The same request starts both paths. Alice sends `POST /api/portfolios/{id}/sales` with `{"ticker":"AAPL","quantity":12}`. The controller calls `PortfolioStockOperationsService.sellStock` through the use-case interface on `main` and directly on the teaching branch. Steps 1 to 5 run in one transaction on each branch.

<details>

<summary>Read the sale step by step in large print</summary>

**1. Load and lock the portfolio**

![Hexagonal. The JPA adapter locks the row, maps it to a plain Java portfolio and returns it through PortfolioPort.](../../.gitbook/assets/read-trace-sale-hexagonal.png)

![Layered. Spring Data locks the row and returns a managed Portfolio entity.](../../.gitbook/assets/read-trace-sale-layered.png)

**2 and 3. Get the quote and sell the shares**

![Both versions. At 150.00 per share, Holding.sell takes ten shares from the first lot and two from the second. Profit is 560.00.](../../.gitbook/assets/read-trace-sale-domain.png)

**4 and 5. Persist the changes and record the sale**

![Hexagonal. The service explicitly saves the portfolio and the sale through two outbound ports.](../../.gitbook/assets/read-trace-save-hexagonal.png)

![Layered. JPA tracks the portfolio. The service explicitly saves only the sale record.](../../.gitbook/assets/read-trace-save-layered.png)

</details>

![Hexagonal version: the service loads and saves the portfolio through PortfolioPort, a JPA adapter and a mapper](../../.gitbook/assets/trace-sale-hexagonal.png)

[Open the full sequence (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/trace-sale-hexagonal.svg)

![Layered version: the service loads the Portfolio entity from a Spring Data repository and never calls save on it](../../.gitbook/assets/trace-sale-layered.png)

[Open the full sequence (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/trace-sale-layered.svg)

After a successful commit, both controllers return `200 OK`.

| Question | `main` (hexagonal) | Teaching branch (layered) |
| --- | --- | --- |
| Can we test a sale in memory? | Yes, with JUnit | Yes, with JUnit |
| Can we compile the portfolio domain with just the JDK? | Yes | The compiler needs JPA and Hibernate types |
| Who rejects a sale of 16 shares? | `Holding.sell` | `Holding.sell` |
| Where is FIFO? | `Holding.sell`, plain Java | `Holding.sell`, inside a JPA entity |
| Who owns the transaction? | The service: Jakarta `@Transactional` on the class | The service: Spring `@Transactional` on each method |
| How is the portfolio loaded? | Port → adapter → mapper | Spring Data returns the entity |
| How is it saved? | `savePortfolio` maps to a JPA entity and calls `save` | JPA tracks the managed entity and writes changes at flush |
| How is lot order restored? | `@OrderBy` followed by stable insertion by purchase time | `@OrderBy` on purchase time and purchase order |

## FIFO lives in the same method

On both branches the service calls `portfolio.sell(AAPL, 12, 150.00)`. The portfolio finds the AAPL holding, and `Holding.sell` walks the lots oldest first: 10 shares from lot 1, then 2 from lot 2. Proceeds 1800.00, cost basis 1240.00, profit 560.00.

Both implementations follow the same FIFO rule ([main](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java), [teaching](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java)). On both branches `sell` is package-private, so only classes in `portfolio.domain` can call it. In production only `Portfolio` does. On the teaching branch, `Holding` is also an `@Entity`. On `main`, the first pass calculates the cost before a second pass changes any lot. This protects the in-memory portfolio if the total cost exceeds the supported range.

### Try the sale without a database

**First, test the business rule.** On either branch, run `./mvnw test -Dtest=PortfolioTest` from the repository root or open `PortfolioTest` in any Java IDE and run it with JUnit. In Windows PowerShell, use `.\mvnw.cmd` in place of `./mvnw`.

The tests create real domain objects and supply the price directly. They run without starting Spring, a database or Docker, and without contacting a price provider.

Find these two cases in [the hexagonal PortfolioTest](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java) and [the layered PortfolioTest](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java).

* Sell **12** shares. The cost of 1240.00 and the three shares left at 120.00 tell you which lot was consumed first.
* Start again and try to sell **16** shares. The domain rejects the sale. Cash and both lots stay unchanged. There is no database transaction to undo a mistake.

The separate `AggregateRootOnlyTest` checks that callers outside the domain package cannot change shares directly through `Holding.buy`, `Holding.sell` or `Lot.reduce`.

**Now remove the persistence libraries.** Maven normally puts the project’s dependencies on the classpath even when a test never calls them. Predict what happens if you take those libraries away **before compiling** the domain. Would taking them away **after compiling** give the same result?

From the root of a full Git clone on `main`, run this command with Bash, Git, `tar` and JDK 25. The Maven wrapper downloads the required jars on first use. On Windows, run it in Git Bash, which is installed with Git.

```bash
bash scripts/compare-sale-domains.sh
```

The [experiment script](https://github.com/alfredorueda/HexaStock/blob/main/scripts/compare-sale-domains.sh) extracts two fixed revisions into temporary directories. It leaves your checkout untouched. It compiles the production sources in `portfolio.domain` and `shared.domain`, including their subpackages, with an empty classpath. If the teaching sources need mapping libraries, the script retries with just those two jars. It then runs each branch’s own `PortfolioTest` with only the compiled classes and JUnit.

| Step | [Hexagonal snapshot](https://github.com/alfredorueda/HexaStock/commit/ceec5aec18dd8d3bb3e279580a581dfb169c75dc) | [Layered snapshot](https://github.com/alfredorueda/HexaStock/commit/1e6e52cc6478c8504025db1faa42fe75371d2427) |
| --- | --- | --- |
| Compile the domain with the JDK alone | Compiles | Missing JPA and Hibernate types |
| Add the mapping jars for compilation | Unnecessary | Compiles |
| Run `PortfolioTest` without either mapping jar | 24 passed | 22 passed |

These counts belong to the two fixed snapshots. Running the tests in a newer checkout can give different totals.

The first compilation failure on the teaching branch is **expected**. Look at [Holding](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java). The compiler must resolve `@Entity` and Hibernate’s `@BatchSize`. Once compiled, the operations exercised here never ask a persistence provider to interpret those annotations. The test counts differ because the suites differ. Both cover Alice’s successful and rejected sales.

**What did we learn?** Both models let you test FIFO in memory. On `main` you can also build the model before choosing an ORM. That independence comes from keeping the mapping outside the domain. A layered design can make the same choice. The experiment covers the domain only. The application service on `main` still uses Jakarta Transactions.

### What changes in a use-case test?

Run `./mvnw test -Dtest=PortfolioStockOperationsServiceTest` on either branch. Both tests use real portfolios and Mockito doubles. Look at what each test replaces.

* [On main](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsServiceTest.java), the test supplies doubles for `PortfolioPort`, `TransactionPort` and `GetStockPriceUseCase`. It checks the order of the calls to load, quote, save and record the sale. The same test applies whether the storage adapter uses MySQL or MongoDB.
* [On the teaching branch](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/PortfolioStockOperationsServiceTest.java), the test replaces two Spring Data repositories and `StockPriceService`. It verifies the locking lookup and checks that the service never calls `save` on the managed portfolio.

A mock can confirm that a call happened. It cannot tell you whether the lots come back in the right order. The [shared repository contract](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/AbstractPortfolioPortContractTest.java) exercises both real adapters. Look for `fifoSurvivesTimestampTiesAndPrecisionLoss`. It reloads the portfolio, sells 12 shares and reloads again to check the identity and quantity of the surviving lot.

To run this last check on `main`, start Docker and use the following command. Testcontainers supplies MySQL and MongoDB.

```bash
./mvnw test "-Dtest=JpaPortfolioRepositoryContractTest,MongoPortfolioRepositoryContractTest"
```

## The service owns the transaction

Both versions record each trade in the history. On `main`, purchases and sales have separate record types. The teaching branch uses a single `Transaction` entity with a type field. Here we are looking at the database transaction that makes the updates succeed or fail together.

One sale is one database transaction on both branches: lock the portfolio, sell, write the history. If the price provider fails or a rule is broken, nothing is saved. The controllers have no `@Transactional`.

The annotation is different:

* **`main`:** [`PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java) has `jakarta.transaction.Transactional` on the class and no Spring annotation. [`SpringAppConfig`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) creates the bean, and Spring applies the transaction.
* **Teaching:** [`PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/PortfolioStockOperationsService.java) is a `@Service`, and each method has Spring's `@Transactional`, as in IAL.

Both also retry the sale after a write conflict. See [Stage 7: protect consistency](../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md).

## The persistence call changes

```java
// main, shortened
Portfolio portfolio = ownedPortfolios.load(user, portfolioId);   // port -> adapter -> mapper
SellResult sellResult = portfolio.sell(ticker, quantity, price);
portfolioPort.savePortfolio(portfolio);                          // mapper -> entity -> save
```

```java
// teaching branch, shortened (the real code puts the first two lines in lockPortfolio)
Portfolio portfolio = portfolios.findByIdForUpdate(portfolioId)    // the entity itself
        .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
SellResult result = portfolio.sell(ticker, quantity, price);
// no explicit save for the managed portfolio: Hibernate writes changes at flush
```

On `main`, `load` gets the portfolio from [`PortfolioPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/PortfolioPort.java), an interface the core owns, and checks that it belongs to the user. [`JpaPortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java) implements it. It locks the row, then [`PortfolioMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/PortfolioMapper.java) copies the JPA entity into a new domain `Portfolio`. JPA does not track that copy. So the service must call `savePortfolio`, which maps it back and calls Spring Data `save`.

On the teaching branch, [`PortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/persistence/PortfolioRepository.java) is a Spring Data interface on the `Portfolio` entity itself, with the same row lock. JPA tracks the entity it returned. At flush, Hibernate detects changes (dirty checking), updates the balance and lot 2, and deletes the empty lot 1. A flush can occur before commit. The transaction can still roll back.

The history row is saved with an explicit call on both branches.

## Lots come back oldest first

FIFO only works if the lots are in purchase order. Both branches put `@OrderBy("purchasedAt ASC, purchaseOrder ASC")` on a JPA mapping: on [`HoldingJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/HoldingJpaEntity.java) on `main`, on `Holding` itself on the teaching branch.

`main` adds a second guard inside the domain. [`HoldingMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/HoldingMapper.java) hands each lot to `Holding.addLotFromPersistence`, which inserts it by purchase time. It keeps the input order for ties, so the adapter still matters. The [MongoDB mapper](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/mongodb/mapper/HoldingDocumentMapper.java) uses the same method.

If purchase times tie, JPA preserves purchase order and MongoDB keeps the array order. The shared repository tests verify FIFO after reload. [Lab 2](../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md) builds on this rule.

The [sell stocks kata](../extra-exercises/coding/sell-stocks-kata/README.md) does it another way: its JPA entities use `@OrderColumn`, so the table stores each lot's position.

## What the hexagon buys, and what it costs

The experiment shows one benefit of a separate domain model. **Who defines the storage contract?** On `main` the application specifies what it needs from storage. Each adapter has to meet those needs. In the teaching version the service uses the operations that a Spring Data repository exposes. Turning that dependency around is **dependency inversion**.

### What this implementation gains

* **An independent domain.** You can change FIFO and run its tests with the JDK and JUnit. [Architecture rule 1](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) guards that boundary. Constructors and collection mappings required by JPA belong to the adapter.
* **A use case you can build from the inside out.** Start with `Portfolio.sell`. Give the service an in-memory implementation of each storage port and a fixed quote. You can demonstrate a sale while a teammate builds the adapters. The [sell stocks kata](../extra-exercises/coding/sell-stocks-kata/README.md) follows this sequence.
* **Replaceable adapters.** The `jpa` and `mongodb` profiles use the same sale service. Row locking and version checks differ. The adapters and their integration tests carry that difference. [Lab 1](../labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) applies the same idea to a price provider.

### What this implementation costs

* **More types to maintain.** Beyond the domain model, the MySQL path for portfolios and history adds 14 types on `main` (2 ports, 2 adapters, 4 mappers, 4 JPA entities and 2 Spring Data repositories). The teaching branch maps the domain entities directly and adds 6 types (2 repositories and 4 JPA converters).
* **More places to change a stored field.** Update the domain class, persistence representation and mapper. Test the round trip through each supported adapter.
* **An explicit save.** The JPA adapter maps the aggregate in both directions. Forget `savePortfolio` and the domain copy changes while the stored portfolio stays the same.

These costs reflect HexaStock’s choices. You can use ports with JPA entities, or keep separate persistence classes in a layered application. A port alone requires neither a mapper nor an explicit save.

## When is hexagonal architecture worth it?

**In HexaStock the ports earn their cost.** The application already supports two storage engines and several price providers. A student can add a provider without touching FIFO, and another can change the lot selection rule without learning a provider’s HTTP format. Both can keep the same sale service.

| If your next change is… | A reasonable choice |
| --- | --- |
| A new sale rule in a small application with one stable JPA store | Keep the rich layered model. Both versions already test that rule in memory. |
| A second quote provider with different error responses | Introduce a port for prices first. The portfolio can stay mapped with JPA. |
| A long-lived trading model shared by several clients and storage adapters that evolve independently | Put the use cases behind input ports and define the external services they need through output ports. Test each adapter against the contract. |

Before adding a port, name a change you expect and a business test you want to keep unchanged when it happens. If the team cannot give an example, start with the simpler design and revisit the boundary when the need appears.

## Check your answer

1. On `main`, a teammate deletes `portfolioPort.savePortfolio(portfolio)` from `sellStock`. Alice sells 12 AAPL. What is in MySQL afterwards?
2. Someone deletes `@OrderBy("purchasedAt ASC, purchaseOrder ASC")` on both branches. Assume distinct purchase times. Where is Alice’s sale still FIFO? What changes if the times tie?
3. Why does the `main` service use Jakarta's `@Transactional` and not Spring's?
4. Imagine keeping every port on `main` but moving all sale decisions into the service. Would the sale still have a rich domain model? What if you kept the decisions in `Holding` and added `@Entity`?
5. Both versions pass the sale tests in memory. Does that prove that both can compile without persistence libraries, or that both store the lots in FIFO order?

<details>

<summary>Check your answer</summary>

1. A SALE row in the history, but the portfolio has not changed: the old balance and all 15 shares. The domain copy was never mapped back. `PortfolioStockOperationsServiceTest` fails, because it checks that `savePortfolio` is called.
2. On `main`: `addLotFromPersistence` still sorts the lots. On the teaching branch the order is whatever the database returns. When two timestamps tie, both JPA mappings need the purchase order to break the tie.
3. HexaStock's Rule 3 (Rule 4 in the kata) lets the application layer depend only on Java, the core and `jakarta.transaction`. With Spring's annotation, the core would depend on Spring.
4. Moving the decisions out would leave an anemic sale model even with all the ports. Adding `@Entity` would preserve the behavior and violate the framework rule on `main`. The layered branch permits that annotation alongside the rest of the mapping.
5. Neither conclusion follows. Compile with an empty classpath to check the dependencies. Save and reload with each real adapter to check the order.

</details>

More: [the teaching branch, class by class](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md) · [dependency inversion in the sale](../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md).

Following the sell-stock tutorial? Continue with [Stage 7, protecting consistency](../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md).
