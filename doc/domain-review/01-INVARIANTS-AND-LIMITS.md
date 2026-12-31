# 1. Inspect invariants and their limits

**Goal:** support a review claim with source and an observable example. An invariant is a rule that valid operations must preserve.

## Follow the supported operation path

`Portfolio` owns cash and a map of holdings; each `Holding` owns ordered lots. Buy and sell coordinate cash with lot changes. Transaction history is stored separately, and application services save both the portfolio and its new financial transaction within the configured database transaction.

| Claim | Current enforcement | Boundary to inspect |
|---|---|---|
| Deposits and withdrawals are positive | `Portfolio.deposit` / `withdraw` | `Money` itself allows negative values for other uses |
| Purchases require enough cash | `Portfolio.buy` | The reconstruction constructor accepts a negative balance; outside the domain, only persistence may call it (rule 13) |
| Sell quantity is positive | `Portfolio.sell` | `ShareQuantity.of(0)` is valid state; `Holding.sell` accepts zero, but only `portfolio.domain` can call it |
| Shares sold cannot exceed shares held | `Holding.sell` | Concurrent requests also need persistence coordination |
| Lots are consumed FIFO | Traversal in purchase order. JPA breaks timestamp ties by `purchaseOrder` | Local timestamps can run backwards when the clock changes |
| Depleted lots leave current state | Iterator removal during sale | Empty holdings remain; transactions are separate history |
| Profit follows selected cost basis | `SellResult.of` computes proceeds minus cost | Public record construction can supply an independent profit |

Inspect [Portfolio.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java), [Holding.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java), and their focused tests. An operation can be well guarded while a constructor skips its checks: see the `Portfolio` and `SellResult` rows above.

## Encapsulation is more than an unmodifiable collection

`Portfolio.getHoldings()` and `Holding.getLots()` return list copies. Callers cannot add or remove elements through those lists. The elements are still the live `Holding` and `Lot` objects, and `getHolding()` returns the live holding too. Two more guards protect the aggregate:

- **The compiler.** `Holding.create`, `buy` and `sell`, and `Lot.create` and `reduce`, are package-private. Only code in `portfolio.domain` can call them. Outside that package, code can read a holding, for example with `getTotalShares()` and `getLots()`, but cannot buy or sell on it. [`AggregateRootOnlyTest`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/AggregateRootOnlyTest.java) fails the build if one of these methods becomes public again.
- **ArchUnit rule 13.** Rebuilding a stored portfolio uses public methods: `addHolding`, `addLotFromPersistence` and the constructors that take an id. They are public because the mappers live in `portfolio.adapter.out.persistence`. [Rule 13](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) fails the build if production code outside `portfolio.domain` and the persistence adapters calls them.

These checks restrict direct calls by code outside the package. Other classes in `portfolio.domain` still have package access.

![Selling through Portfolio moves cash; a service that sells on a fetched Holding does not compile, and a service that adds a stored lot fails rule 13](../../.gitbook/assets/review-leaky-boundary.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/domain-review/diagrams/Rendered/review-leaky-boundary.svg)

**Try it: explain the guard.** Work on a practice branch and undo each change afterwards.

1. In `PortfolioStockOperationsService.sellStock`, temporarily replace `portfolio.sell(ticker, quantity, price)` with `portfolio.getHolding(ticker).sell(quantity, price)`. Run `./mvnw compile` and read the error.
2. Explain what would break if that call compiled.
3. Explain why these methods are package-private and not private.
4. Now add a method to the same service that receives a `Portfolio`, a `Ticker` and a `Lot` and calls `portfolio.getHolding(ticker).addLotFromPersistence(lot)`. It compiles. Run `./mvnw test -Dgroups=architecture` and read the rule 13 failure.

<details>

<summary>Check your answer</summary>

1. The compiler reports that `sell` is not public in `Holding` and cannot be accessed from outside its package. The service lives in `portfolio.application.service`, another package.
2. The lots would shrink, but nothing would add the proceeds, so shares fall and cash does not rise. Every service that sold this way would also have to repeat the checks and the cash update from `Portfolio.sell`, so the sale rule would be copied in many places.
3. `Portfolio` and `Holding` are different classes. A private `Holding.sell` would be hidden from `Portfolio` too. Package-private opens it to the classes in `portfolio.domain` and to nothing else. Java packages do not nest for access, so `portfolio.domain.transaction` cannot call it either.
4. `addLotFromPersistence` must be public, because the mappers in `portfolio.adapter.out.persistence` call it. The compiler cannot tell a mapper from a service, so rule 13 does: the failure names the service and the call. A rebuild adds shares without taking any cash. The test fixture [`ServiceThatAddsSharesWithoutPaying`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/forbidden/portfolio/application/service/ServiceThatAddsSharesWithoutPaying.java) breaks the rule in the same way.

</details>

## Value objects reduce, but do not eliminate, invalid states

`Money`, `Price`, `ShareQuantity`, and `Ticker` distinguish meanings that primitives would conflate. Inspect the order of rounding and validation: `Price` rounds to two decimals first and then checks that the result is positive, so 0.004 is rejected. In the other order, 0.004 would become a price of zero.

Records provide final component fields, not automatic deep immutability or complete validation. A record containing a mutable collection needs defensive handling. A public canonical constructor is still available even if a convenience factory computes derived fields. See the [Java 25 Record contract](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Record.html).

## History and reporting

The sealed `Transaction` hierarchy has four record variants: deposit, withdrawal, purchase, and sale. Variant fields express their different meanings. Interface accessors and the flat REST DTO still use null/zero defaults for inapplicable fields; a sealed hierarchy does not eliminate every nullable representation.

Constructors validate required values, but do not prove that a recorded transaction corresponds to a committed portfolio operation. A transaction boundary protects atomic persistence when correctly configured; it cannot detect a programmer omitting the history write. Verify both records and state in integration tests, including rollback cases.

`HoldingPerformanceCalculator` combines historical purchases and realized profit with current remaining lots. This is a deliberate combination of different measures, not intrinsically a modeling defect. It does require consistent inputs. The [reporting lessons](../tutorial/portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md) explain the calculation and alternatives.

## Scope is part of correctness

The project models integer shares and single-currency amounts with simplified quoting and FIFO accounting. Fees, taxes, dividends, corporate actions, and order execution are not baseline capabilities.

{% hint style="success" %}

**Checkpoint:** produce one supported invariant claim, one guard and the build check that enforces it, and one proposed improvement for a path that still skips a rule, such as a constructor in the table. Keep the proposal separate from a description of existing behavior.

{% endhint %}

Next: [compare model alternatives](02-MODEL-ALTERNATIVES.md).
