---
description: Follow Alice's sale through the hexagonal version and the layered version of HexaStock.
---

# Trace a sale through both versions

**Optional.** Best after [Sell stage 6](../tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md) or Exercise 3 of the [sell stocks kata](../extra-exercises/coding/sell-stocks-kata/README.md). **Prerequisite:** [From IAL to ISD](../architecture/LAI-TO-DSI.md) (ISD: Information Systems Design). **Outcome:** you can follow one request through both versions and explain who decides which shares to sell and who saves the result.

HexaStock exists twice. Branch `main` is hexagonal. Branch [`teaching/lai-to-dsi-layered`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md) is layered, as in the Internet Applications Laboratory course (IAL in English, LAI in Catalan). Both sell with the same business rules. Only `main` has [users who sign in](../frontend/02-SIGNING-IN.md).

We follow one request on each branch: Alice sells 12 AAPL at 150.00. She holds lot 1 (10 at 100.00) and lot 2 (5 at 120.00).

**Both architectures support Domain-Driven Design (DDD).** Both versions use the same tactical DDD patterns for this sale. `Portfolio` is the entry point for changing cash and shares (the **aggregate root**). `Holding` and `Lot` are entities with their own rules. Values such as `Money` and `ShareQuantity` keep amounts and share counts distinct.

A **rich domain model** puts decisions like “Can Alice sell this many shares?” in the objects that own the data. A model becomes **anemic** when those objects merely hold data and services make the decisions for them. Either can happen with layers or with ports and adapters. Compare step 3 with step 4. Which decision belongs to the domain, and which one depends on persistence?

## The picture

The same request starts both paths. Alice sends `POST /api/portfolios/{id}/sales` with `{"ticker":"AAPL","quantity":12}`. The controller calls `PortfolioStockOperationsService.sellStock` through the use-case interface on `main` and directly on the teaching branch. Steps 1 to 5 run in one transaction on each branch.

### 1. Load and lock the portfolio

![Hexagonal. The JPA adapter locks the row, maps it to a plain Java portfolio and returns it through PortfolioPort.](../../.gitbook/assets/read-trace-sale-hexagonal.png)

![Layered. Spring Data locks the row and returns a managed Portfolio entity.](../../.gitbook/assets/read-trace-sale-layered.png)

### 2 and 3. Get the quote and sell the shares

![Both versions. At 150.00 per share, Holding.sell takes ten shares from the first lot and two from the second. Profit is 560.00.](../../.gitbook/assets/read-trace-sale-domain.png)

### 4 and 5. Persist the changes and record the sale

![Hexagonal. The service explicitly saves the portfolio and the sale through two outbound ports.](../../.gitbook/assets/read-trace-save-hexagonal.png)

![Layered. JPA tracks the portfolio. The service explicitly saves only the sale record.](../../.gitbook/assets/read-trace-save-layered.png)

After a successful commit, both controllers return `200 OK`. For every class and call in a single sequence, open the [hexagonal SVG](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/trace-sale-hexagonal.svg) or the [layered SVG](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/trace-sale-layered.svg). You can zoom into either file.

| Question | `main` (hexagonal) | Teaching branch (layered) |
| --- | --- | --- |
| Who rejects a sale of 16 shares? | `Holding.sell` | `Holding.sell` |
| Where is FIFO? | `Holding.sell`, plain Java | `Holding.sell`, inside a JPA entity |
| Who owns the transaction? | The service: Jakarta `@Transactional` on the class | The service: Spring `@Transactional` on each method |
| How is the portfolio loaded? | Port → adapter → mapper | Spring Data returns the entity |
| How is it saved? | `savePortfolio`: mapper → entity → `save` | No call: JPA writes the changes at commit |
| Who keeps the lots in order? | `@OrderBy` **and** the domain | `@OrderBy` only |

## FIFO lives in the same method

On both branches the service calls `portfolio.sell(AAPL, 12, 150.00)`. The portfolio finds the AAPL holding, and `Holding.sell` walks the lots oldest first: 10 shares from lot 1, then 2 from lot 2. Proceeds 1800.00, cost basis 1240.00, profit 560.00.

The loop executes the same instructions ([main](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java), [teaching](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java)). On both branches `sell` is package-private, so only classes in `portfolio.domain` can call it; in production only `Portfolio` does. On the teaching branch, `Holding` is also an `@Entity`.

### Try the sale without a database

Run `./mvnw test -Dtest=PortfolioTest,AggregateRootOnlyTest` on either branch. Compare `PortfolioTest` on [main](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java) and [the teaching branch](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java).

* Sell **12** shares. The cost of 1240.00 and the three shares left at 120.00 tell you which lot was consumed first.
* Start again with the same two lots and try to sell **16** shares. The domain rejects the sale. Cash and both lot quantities stay unchanged. There is no transaction to roll back in this test.

The teaching version needs the mapping annotations on the classpath. Neither test starts Hibernate, Spring or a database. `AggregateRootOnlyTest` checks that callers outside the domain package cannot change shares directly through `Holding.buy`, `Holding.sell` or `Lot.reduce`.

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
// no save: JPA writes the changes at commit
```

On `main`, `load` gets the portfolio from [`PortfolioPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/PortfolioPort.java), an interface the core owns, and checks that it belongs to the user. [`JpaPortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java) implements it. It locks the row, then [`PortfolioMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/PortfolioMapper.java) copies the JPA entity into a new domain `Portfolio`. JPA does not track that copy. So the service must call `savePortfolio`, which maps it back and calls Spring Data `save`.

On the teaching branch, [`PortfolioRepository`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/persistence/PortfolioRepository.java) is a Spring Data interface on the `Portfolio` entity itself, with the same row lock. JPA tracks the entity it returned. At commit, Hibernate sees what changed (dirty checking): it updates the balance and lot 2, and deletes the empty lot 1.

The history row is saved with an explicit call on both branches.

## Lots come back oldest first

FIFO only works if the lots are in purchase order. Both branches put `@OrderBy("purchasedAt ASC, purchaseOrder ASC")` on a JPA mapping: on [`HoldingJpaEntity`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/entity/HoldingJpaEntity.java) on `main`, on `Holding` itself on the teaching branch.

`main` adds a second guard inside the domain. [`HoldingMapper`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/HoldingMapper.java) hands each lot to `Holding.addLotFromPersistence`, which inserts it by purchase time. The domain does not trust the adapter, and the [MongoDB mapper](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/mongodb/mapper/HoldingDocumentMapper.java) uses the same method.

If purchase times tie, JPA preserves purchase order and MongoDB keeps the array order. The shared repository tests verify FIFO after reload. [Lab 2](../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md) builds on this rule.

The [sell stocks kata](../extra-exercises/coding/sell-stocks-kata/README.md) does it another way: its JPA entities use `@OrderColumn`, so the table stores each lot's position.

## What the hexagon buys, and what it costs

Read these trade-offs as choices made in HexaStock. Ports change who owns the persistence contract. A separate decision on `main` keeps JPA annotations out of the domain by mapping two sets of classes. A layered application could also use separate persistence classes. A port alone requires neither a mapper nor an explicit save.

{% hint style="info" %}

**What this implementation gains**

* **A plain Java domain.** Rule 1 in [`ArchitectureRules`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) keeps JPA and Spring out. The domain classes can evolve without meeting JPA constructor and mapping requirements.
* **Swappable storage.** MongoDB is a second adapter behind `PortfolioPort`. Start with the `mongodb` profile and no service changes.
* **Dependency inversion.** The database adapters implement an interface owned by the application.

{% endhint %}

{% hint style="warning" %}

**What this implementation costs**

* **More classes.** Storing portfolios and history in MySQL takes 14 classes on `main` (2 ports, 2 adapters, 4 mappers, 4 JPA entities, 2 Spring Data repositories). The teaching branch needs 6 (2 repositories, 4 JPA `AttributeConverter`s for value objects).
* **Mapping code.** A new field goes into the domain class, the JPA entity and the mapper.
* **An explicit save.** The whole aggregate is copied on every load and save, and a missing `savePortfolio` loses the change.

{% endhint %}

## Check your answer

1. On `main`, a teammate deletes `portfolioPort.savePortfolio(portfolio)` from `sellStock`. Alice sells 12 AAPL. What is in MySQL afterwards?
2. Someone deletes `@OrderBy("purchasedAt ASC, purchaseOrder ASC")` on both branches. Assume distinct purchase times. Where is Alice’s sale still FIFO? What changes if the times tie?
3. Why does the `main` service use Jakarta's `@Transactional` and not Spring's?
4. Imagine keeping every port on `main` but moving all sale decisions into the service. Would the sale still have a rich domain model? What if you kept the decisions in `Holding` and added `@Entity`?

<details>

<summary>Check your answer</summary>

1. A SALE row in the history, but the portfolio has not changed: the old balance and all 15 shares. The domain copy was never mapped back. `PortfolioStockOperationsServiceTest` fails, because it checks that `savePortfolio` is called.
2. On `main`: `addLotFromPersistence` still sorts the lots. On the teaching branch the order is whatever the database returns. When two timestamps tie, both JPA mappings need the purchase order to break the tie.
3. HexaStock's Rule 3 (Rule 4 in the kata) lets the application layer depend only on Java, the core and `jakarta.transaction`. With Spring's annotation, the core would depend on Spring.
4. Moving the decisions out would leave an anemic sale model even with all the ports. Adding `@Entity` would preserve the behavior and violate the framework rule on `main`. The layered branch permits that annotation alongside the rest of the mapping.

</details>

More: [the teaching branch, class by class](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md) · [dependency inversion in the sale](../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md).

Next: [let the build guard the boundaries](LESSON-GUARD-THE-BOUNDARIES.md).
