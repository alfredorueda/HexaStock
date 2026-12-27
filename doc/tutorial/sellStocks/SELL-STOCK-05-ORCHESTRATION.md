# 5. Coordinate the use case

**Goal:** Separate application orchestration from domain decisions.

**Time:** 10–15 min.

## Read the use-case contract

The sell member of [PortfolioStockOperationsUseCase.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/in/PortfolioStockOperationsUseCase.java) is:

```java
SellResult sellStock(PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity);
```

The contract uses domain types. Its implementation, [PortfolioStockOperationsService.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java), coordinates three collaborators:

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
public SellResult sellStock(PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity) {
    Portfolio portfolio = portfolioPort.getPortfolioById(portfolioId)
            .orElseThrow(() -> new PortfolioNotFoundException(portfolioId.value()));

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

The service coordinates the use case, including what to do when a portfolio is missing. It does not calculate FIFO cost basis, choose lots or change the balance; the domain does.

![Application service loads portfolio, obtains price, delegates the sale, saves portfolio and records the transaction](../../../.gitbook/assets/sell-application-service.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-application-service.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-application-service.puml)

## Keep orchestration out of the algorithm

A tempting shortcut: loop over `portfolio.getHolding(ticker).getLots()` in the service, call `lot.reduce(...)`, then `portfolio.deposit(...)`. This copies the FIFO rule and splits the share update from its cash update. The service could credit cash for more shares than the loop sold.

Use the single call `portfolio.sell(ticker, quantity, price)`: it keeps both updates in one domain operation.

![Responsibility split: service coordinates ports; Portfolio credits cash; Holding chooses FIFO lots; Lot checks and reduces its quantity](../../../.gitbook/assets/sell-orchestrator-vs-aggregate.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-orchestrator-vs-aggregate.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-orchestrator-vs-aggregate.puml)

## Distinguish an outcome from a historical record

`SellResult` is an immutable value returned to the caller. `Transaction.createSale(...)` creates a separate historical entity with its own lifecycle; the service saves it through `TransactionPort`.

**Wiring:** [SpringAppConfig.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) builds the service bean with the selected persistence adapters and `getStockPriceUseCase()`.

## Checkpoint

If `transactionPort.save(...)` fails after `savePortfolio(...)` returns, is the sale safely complete? Identify the domain responsibility and the infrastructure responsibility.

**Check your answer:** The domain has calculated and applied the in-memory sale, but completion depends on the surrounding transaction. The persistence writes must commit together or roll back together; a successful repository method return alone does not mean commit.

---

[Previous](SELL-STOCK-04-HTTP-AND-PORTS.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 6](SELL-STOCK-06-PERSISTENCE.md)
