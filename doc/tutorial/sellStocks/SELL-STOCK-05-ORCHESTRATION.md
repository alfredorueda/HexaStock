---
description: Separate application orchestration from domain decisions.
---

# 5. Coordinate the use case

![Stage 5 of 9](../../../.gitbook/assets/sell-path-5.png)

**Time:** 10–15 min.

## Read the use-case contract

The browser supplied the ticker and quantity. Look for the line below that obtains a price before calling `portfolio.sell`.

The sell member of [PortfolioStockOperationsUseCase.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/in/PortfolioStockOperationsUseCase.java) is:

```java
SellResult sellStock(UserId user, PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity);
```

The contract uses domain types, and the user comes first, as in every use case of `portfolio` (ArchUnit rule 14). Its implementation, [PortfolioStockOperationsService.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java), coordinates three collaborators:

| Collaborator | Kind | What the use case needs |
| --- | --- | --- |
| `PortfolioPort` | Portfolio outbound port | Retrieve and persist portfolio state |
| `GetStockPriceUseCase` | Market data inbound port | Fetch a `StockPrice` quote containing a `Price` |
| `TransactionPort` | Portfolio outbound port | Persist a separate transaction record |

Why not call `StockPriceProviderPort`? It belongs inside `marketdata`. Other features may use only its public contract, the `application.port.in` and `domain` packages (ArchUnit [rule 9](../../architecture/ARCHITECTURE-MAP.md)). Inside `marketdata`, `GetStockPriceService` calls the provider port.

## Follow the actual service method

`@Transactional` on the class and `@RetryOnWriteConflict` on the method are explained in [Stage 7](SELL-STOCK-07-CONSISTENCY.md).

```java
@Override
@RetryOnWriteConflict
public SellResult sellStock(UserId user, PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity) {
    Portfolio portfolio = ownedPortfolios.load(user, portfolioId);

    StockPrice stockPrice = getStockPriceUseCase.getPrice(ticker);
    Price price = stockPrice.price();

    SellResult sellResult = portfolio.sell(ticker, quantity, price);
    portfolioPort.savePortfolio(portfolio);

    Transaction transaction = Transaction.createSale(
            portfolioId, ticker, quantity, price, sellResult.proceeds(), sellResult.profit());
    transactionPort.save(transaction);

    return sellResult;
}
```

`ownedPortfolios.load` gets the portfolio from `PortfolioPort` and checks that it [belongs to the user](../../frontend/02-SIGNING-IN.md#two-questions-before-every-sale); if there is no such portfolio, or it is somebody else's, it throws `PortfolioNotFoundException`.

The service coordinates the use case, including what to do when a portfolio is missing. It does not calculate FIFO cost basis, choose lots or change the balance; the domain does.

![Application service loads portfolio, obtains price, delegates the sale, saves portfolio and records the transaction](../../../.gitbook/assets/sell-application-service.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-application-service.svg)

## Keep orchestration out of the algorithm

{% hint style="info" %}

**A shortcut the design blocks:** the service could loop over `portfolio.getHolding(ticker).getLots()`, call `lot.reduce(...)` on each lot, then call `portfolio.deposit(...)`. This would copy the FIFO rule and split the share update from its cash update, so the service could credit cash for more shares than the loop sold. `Lot.reduce` is package-private, so this loop does not compile in `portfolio.application.service` ([Stage 3](SELL-STOCK-03-FIFO.md#let-the-compiler-guard-the-root)).

{% endhint %}

Use the single call `portfolio.sell(ticker, quantity, price)`: it keeps both updates in one domain operation.

![Responsibility split: service coordinates ports; Portfolio credits cash; Holding chooses FIFO lots; Lot checks and reduces its quantity](../../../.gitbook/assets/sell-orchestrator-vs-aggregate.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-orchestrator-vs-aggregate.svg)

## Distinguish an outcome from a historical record

`SellResult` is an immutable value returned to the caller. `Transaction.createSale(...)` creates a separate historical entity with its own lifecycle; the service saves it through `TransactionPort`.

**Wiring:** [SpringAppConfig.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) builds the service bean with the selected persistence adapters and `getStockPriceUseCase()`.

## Checkpoint

Which call obtains the price? Which call decides which lots to sell? Find the two calls that save the results.

<details>

<summary>Check your answer</summary>

The service asks `getStockPriceUseCase.getPrice(ticker)` for a quote. It calls `portfolio.sell(...)`, which delegates lot selection to `Holding.sell`. Then `portfolioPort.savePortfolio(portfolio)` saves the portfolio and `transactionPort.save(transaction)` records the sale.

</details>

**Looking ahead.** What if the second write fails? [Stage 7](SELL-STOCK-07-CONSISTENCY.md) explains how the two writes commit or roll back together.

---

[Previous](SELL-STOCK-04-HTTP-AND-PORTS.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 6](SELL-STOCK-06-PERSISTENCE.md)
