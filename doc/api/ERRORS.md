# API Errors and Validation Order

**Goal:** distinguish an expected business rejection from an infrastructure failure.

![Each request stops at the first gate that fails](../../.gitbook/assets/api-validation-gates.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/api/diagrams/Rendered/api-validation-gates.svg)

## Handled application exceptions

Three exception handlers, one each in `portfolio`, `marketdata` and `shared`, map these exception types to `application/problem+json` responses using Spring `ProblemDetail`:

| Exception | Status | Title | Handler |
|---|---|---|---|
| `PortfolioNotFoundException` | 404 | Portfolio Not Found | `PortfolioExceptionHandler` |
| `HoldingNotFoundException` | 404 | Holding Not Found | `PortfolioExceptionHandler` |
| `InvalidAmountException` | 400 | Invalid Amount | `SharedExceptionHandler` |
| `InvalidQuantityException` | 400 | Invalid Quantity | `SharedExceptionHandler` |
| `InvalidTickerException` | 400 | Invalid Ticker | `SharedExceptionHandler` |
| `ConflictQuantityException` | 409 | Conflict Quantity | `PortfolioExceptionHandler` |
| `InsufficientFundsException` | 409 | Insufficient Funds | `PortfolioExceptionHandler` |
| `ExternalApiException` | 503 | External API Error | `MarketDataExceptionHandler` |

The handlers live in `portfolio.adapter.in.web`, `shared.adapter.in.web` and `marketdata.adapter.in.web`. Spring applies each handler to every controller, so a purchase that cannot get a quote still returns 503 from `MarketDataExceptionHandler`.

For example, a zero-quantity sale produces:

```json
{
  "title": "Invalid Quantity",
  "status": 400,
  "detail": "Quantity must be positive: 0",
  "instance": "/api/portfolios/example/sales"
}
```

There is no `type` member: Spring Framework 7 leaves out the default value, and RFC 9457 says a missing `type` means `about:blank` (see [ADR-018](../architecture/adr/ADR-018-java-25-and-spring-boot-4.md)).

The example path is illustrative. `detail` comes from the exception; provider-specific messages vary. Parse the status and documented structure rather than treating every message as a permanent machine identifier.

The handlers do not handle every possible exception. Malformed JSON, missing fields, null values and unexpected infrastructure failures may follow framework handling or an unhandled-error path. Do not extend the table into a claim that all conceivable failures have this exact format.

## Why validation order matters

For a purchase or sale, the controller constructs `PortfolioId`, `Ticker` and a positive `ShareQuantity` before invoking the service. Ticker and quantity conversion failures therefore happen before the portfolio lookup.

The service then loads the portfolio and obtains a quote before invoking the domain trade operation.

{% hint style="warning" %}

**Quote first, business rule second.** If the quote provider fails, that failure can be observed before an insufficient-funds or missing-holding check. Acceptance criteria for those business errors assume successful quote retrieval.

{% endhint %}

For cash operations, `Money` is constructed before service entry; the service looks up the portfolio before invoking the positive-amount business check. A valid zero amount and a malformed null amount are not the same path.

## Read errors as teaching evidence

A REST slice test can verify translation by making a mocked use case throw an exception. An integration test must establish the actual triggering condition. To learn the complete distinction, follow [Stage 8: trace failures](../tutorial/sellStocks/SELL-STOCK-08-ERRORS.md).

Next: [US-01: Create Portfolio](US-01-CREATE-PORTFOLIO.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
