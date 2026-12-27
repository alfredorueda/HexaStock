# 8. Trace failures

**Goal:** Locate each failure and explain its HTTP response.

**Time:** 10–15 min.

## Follow the first failing boundary

Error order matters. The controller builds value objects first; then the service loads the portfolio, fetches a price and calls the aggregate. The first failure stops the path.

Three `@ControllerAdvice` classes, each in the web adapter of the code that owns the exception, return `ProblemDetail` responses (RFC 9457): [SharedExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/shared/adapter/in/web/SharedExceptionHandler.java), [PortfolioExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioExceptionHandler.java) and [MarketDataExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/in/web/MarketDataExceptionHandler.java). Every `@ControllerAdvice` applies to all controllers, so a quote failure during a sale gets 503 from the market data handler.

| Condition | Origin | Exception | HTTP / title | Handler |
| --- | --- | --- | --- | --- |
| Zero or negative quantity | `ShareQuantity.positive(...)` in controller | `InvalidQuantityException` | 400 / Invalid Quantity | Shared |
| Invalid ticker format | `Ticker.of(...)` in controller | `InvalidTickerException` | 400 / Invalid Ticker | Shared |
| Missing portfolio | Application service lookup | `PortfolioNotFoundException` | 404 / Portfolio Not Found | Portfolio |
| Ticker not held | `Portfolio.sell(...)` | `HoldingNotFoundException` | 404 / Holding Not Found | Portfolio |
| Not enough shares | `Holding.sell(...)` | `ConflictQuantityException` | 409 / Conflict Quantity | Portfolio |
| Quote provider failure | Market data provider adapter | `ExternalApiException` | 503 / External API Error | Market data |

A missing portfolio is an **application exception**: there is no aggregate to call yet. A missing holding or too few shares raise **domain exceptions** inside the aggregate.

## Invalid quantity: stop before orchestration

`ShareQuantity.positive(0)` throws with detail `Quantity must be positive: 0`. There is no repository or price-provider call.

![Zero quantity is rejected in the controller before the use case; SharedExceptionHandler returns HTTP 400](../../../.gitbook/assets/sell-error-invalid-quantity.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-invalid-quantity.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-error-invalid-quantity.puml)

## Missing portfolio: stop before the provider

The lookup is empty, so the service throws `PortfolioNotFoundException` with detail `Portfolio not found with id: <id>`. There is no price lookup, domain sale or save.

![An empty portfolio lookup raises an application exception; PortfolioExceptionHandler returns HTTP 404 before price retrieval](../../../.gitbook/assets/sell-error-portfolio-not-found.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-portfolio-not-found.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-error-portfolio-not-found.puml)

## Overselling: stop before mutation

Assume the portfolio owns **10 AAPL shares** and the request sells **100**. After the quote arrives, `Holding.sell(...)` rejects it before touching any lot. The response is **409 Conflict** with these fields, plus the `instance` path that Spring adds:

```json
{
  "title": "Conflict Quantity",
  "detail": "Not enough shares to sell. Available: 10, Requested: 100",
  "status": 409
}
```

![Holding rejects 100 requested shares when 10 are available; no mutation occurs and PortfolioExceptionHandler returns HTTP 409](../../../.gitbook/assets/sell-error-sell-more-than-owned.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-sell-more-than-owned.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-error-sell-more-than-owned.puml)

`sellMoreThanOwned_returns409` in `PortfolioTradingRestIntegrationTest` buys 5 shares and requests 10: same exception, same contract.

## Keep the error contract precise

Failures not in the table, such as malformed JSON, are left to Spring, not to these handlers; see the [error reference](../../api/ERRORS.md).

## Checkpoint

For a valid request with both a missing portfolio and an unavailable provider, which error is reached? Repeat the reasoning for an existing portfolio with too few shares and an unavailable provider.

**Check your answer:** A missing portfolio produces **404** before any provider call. For an existing portfolio, the provider is called before the inventory check; if it throws `ExternalApiException`, the response is **503**, even though the shares would also be insufficient.

---

[Previous](SELL-STOCK-07-CONSISTENCY.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 9](SELL-STOCK-09-VERIFICATION.md)
