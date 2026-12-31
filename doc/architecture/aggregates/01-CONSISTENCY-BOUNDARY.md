# 1. Choose a Consistency Boundary

**Goal:** decide which objects must collaborate to complete a sale correctly.

## Begin with a failure

Imagine code that sells 12 shares from a holding and forgets to increase portfolio cash. The lot arithmetic is correct, yet the portfolio is wrong. This tells us that share consumption and the cash update belong to one business operation.

An aggregate groups the state needed to enforce such rules. Its root is the only entry point for business updates, and the build checks it, as shown below. In HexaStock:

- `Portfolio` owns the cash balance and holdings. It knows its owner only by `UserId`.
- `Holding` groups lots for one ticker.
- `Lot` tracks a purchase price, purchase time and remaining shares.

`Portfolio.sell` validates the command, delegates FIFO consumption to `Holding.sell`, then adds the proceeds to cash. It does not need to read every past financial transaction to perform this calculation.

![Portfolio, holdings and lots form the sale model](../../../.gitbook/assets/sell-domain-model.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-model.svg)

## Separate business records from database transactions

A financial transaction records an operation that happened. The domain uses four record types: `DepositTransaction`, `WithdrawalTransaction`, `PurchaseTransaction` and `SaleTransaction`. They implement the sealed `Transaction` interface and refer to the portfolio by ID.

A database transaction groups writes so that they commit or roll back together. The sale service coordinates these writes:

1. Load the portfolio through `PortfolioPort`, and check that it belongs to the user.
2. Fetch a quote from the market-data feature through `GetStockPriceUseCase`.
3. Invoke `portfolio.sell(...)`.
4. Save the portfolio.
5. Create and save the sale record through `TransactionPort`.

The two persisted representations can participate in one database transaction without belonging to one in-memory aggregate. See [the service walkthrough](../../tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md) for the actual code.

**A deliberate trade-off.** [Evans recommends asynchronous updates across aggregate boundaries](https://www.domainlanguage.com/wp-content/uploads/2016/05/DDD_Reference_2015-03.pdf#page=23). HexaStock instead writes the portfolio and a separate financial record synchronously. That choice lets a failed record insertion roll back the portfolio change in the same database. It couples both writes to one transaction manager. Moving history to a separate service would require a new consistency design.

Saving the portfolio first does not mean it has already committed. The surrounding transaction completes after the service invocation. A persistence failure must roll back both writes; database integration tests are needed to establish that behavior.

## See how the build guards the boundary

The intended entry point for business changes is `Portfolio`. The build checks specific parts of that design.

- `Holding.buy`, `Holding.sell` and `Lot.reduce` are package-private, so only code in `portfolio.domain` can call them. A service can get a holding with `getHolding(...)` and read it, but `holding.sell(...)` does not compile there.
- `getHoldings()` and `getLots()` return unmodifiable copies, so callers cannot add or remove entries through them.
- Rebuilding a stored portfolio uses public methods such as `addHolding` and `addLotFromPersistence`, because the mappers live in `portfolio.adapter.out.persistence`. ArchUnit rule 13 fails the build if production code outside `portfolio.domain` and the persistence adapters calls them.

[Lesson 1 of the domain review](../../domain-review/01-INVARIANTS-AND-LIMITS.md) explains both guards and lets you try them.

## Identify the limits of the boundary

An aggregate is not a concurrency mechanism. Two requests can load the same state unless persistence coordinates them. The JPA adapter uses pessimistic locking; MongoDB uses version checks and retries. Study [consistency](../../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) after understanding the single-request operation.

Do not infer that every possible portfolio state is valid merely because it has a constructor. For example, the reconstruction constructor accepts any `Money` balance, a negative one included. Outside `portfolio.domain`, rule 13 lets only the persistence adapters call it; operation-level checks and construction-time validation are still different responsibilities.

## Checkpoint

Must the portfolio load its entire transaction history to reject a sale of 20 shares when it holds 15?

<details>

<summary>Check your answer</summary>

No. Current holdings provide the necessary quantity. The application still records a successful sale consistently with the state change, but history is not required for this availability decision.

</details>

[Back to the learning path](../../DDD%20Portfolio%20and%20Transactions.md) · [Next: history and scale](02-HISTORY-AND-SCALE.md)
