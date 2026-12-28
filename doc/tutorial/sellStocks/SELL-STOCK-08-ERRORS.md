---
description: Locate each failure and explain its HTTP response.
---

# 8. Trace failures

![Stage 8 of 9](../../../.gitbook/assets/read-sell-path-8.png)

**Time:** 10–15 min.

## Follow the first failing boundary

Error order matters. Without a valid access token the request never reaches the controller: Spring Security answers 401 `Sign In Required` ([signing in](../../frontend/02-SIGNING-IN.md)). After that, the controller builds value objects first; then the service loads the portfolio, fetches a price and calls the aggregate. The first failure stops the path.

![Five checks in order; the first one that fails picks the HTTP error](../../../.gitbook/assets/read-sell-error-gates.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-gates.svg)

Three `@ControllerAdvice` classes answer a failed sale, each in the web adapter of its owner. They return `ProblemDetail` responses (RFC 9457, which replaced RFC 7807): [SharedExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/shared/adapter/in/web/SharedExceptionHandler.java), [PortfolioExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioExceptionHandler.java) and [MarketDataExceptionHandler.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/in/web/MarketDataExceptionHandler.java). Every `@ControllerAdvice` applies to all controllers, so a quote failure during a sale gets 503 from the market data handler.

| Condition | Origin | Exception | HTTP / title | Handler |
| --- | --- | --- | --- | --- |
| Zero or negative quantity | `ShareQuantity.positive(...)` in controller | `InvalidQuantityException` | 400 / Invalid Quantity | Shared |
| Invalid ticker format | `Ticker.of(...)` in controller | `InvalidTickerException` | 400 / Invalid Ticker | Shared |
| Missing portfolio, or somebody else's | Application service lookup | `PortfolioNotFoundException` | 404 / Portfolio Not Found | Portfolio |
| Ticker not held | `Portfolio.sell(...)` | `HoldingNotFoundException` | 404 / Holding Not Found | Portfolio |
| Not enough shares | `Holding.sell(...)` | `ConflictQuantityException` | 409 / Conflict Quantity | Portfolio |
| Quote provider failure | Market data provider adapter | `ExternalApiException` | 503 / External API Error | Market data |
| Other requests keep changing or locking the same portfolio | Database, after the [retries](SELL-STOCK-07-CONSISTENCY.md#mongodb-detect-conflicts-and-retry) | `ConcurrencyFailureException` | 409 / Concurrent Update | Portfolio |

A missing portfolio is an **application exception**: there is no aggregate to call yet. A missing holding or too few shares raise **domain exceptions** inside the aggregate.

## Invalid quantity: stop before orchestration

`ShareQuantity.positive(0)` throws with detail `Quantity must be positive: 0`. There is no repository or price-provider call.

![The controller rejects zero quantity with HTTP 400; the use case is never called](../../../.gitbook/assets/sell-error-invalid-quantity.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-invalid-quantity.svg)

## Missing portfolio: stop before the provider

The lookup is empty, so the service throws `PortfolioNotFoundException` with detail `Portfolio not found with id: <id>`. There is no price lookup, domain sale or save.

![A missing portfolio raises an application exception: HTTP 404, no price lookup](../../../.gitbook/assets/read-sell-error-portfolio-not-found.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-portfolio-not-found.svg)

## Overselling: stop before mutation

Assume the portfolio owns **10 AAPL shares** and the request sells **100**. After the quote arrives, `Holding.sell(...)` rejects it before touching any lot. The response is **409 Conflict** with this body:

```json
{
  "title": "Conflict Quantity",
  "detail": "Not enough shares to sell. Available: 10, Requested: 100",
  "status": 409
}
```

![Holding rejects 100 shares when 10 are available: nothing changes, HTTP 409](../../../.gitbook/assets/read-sell-error-sell-more-than-owned.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-error-sell-more-than-owned.svg)

`sellMoreThanOwned_returns409` in `PortfolioTradingRestIntegrationTest` buys 5 shares and requests 10: same exception, same contract.

## Keep the error contract precise

Failures not in the table, such as malformed JSON, are left to Spring, not to these handlers; see the [error reference](../../api/ERRORS.md).

## Checkpoint

For a valid request with both a missing portfolio and an unavailable provider, which error is reached? Repeat the reasoning for an existing portfolio with too few shares and an unavailable provider.

<details>

<summary>Check your answer</summary>

A missing portfolio produces **404** before any provider call. For an existing portfolio, the provider is called before the inventory check; if it throws `ExternalApiException`, the response is **503**, even though the shares would also be insufficient.

</details>

---

[Previous](SELL-STOCK-07-CONSISTENCY.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 9](SELL-STOCK-09-VERIFICATION.md)
