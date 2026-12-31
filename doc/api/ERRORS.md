# API Errors and Validation Order

**Goal:** distinguish an expected business rejection from an infrastructure failure.

![Trades and cash operations check the token, input and ownership. Only trades need a quote before the domain rule runs.](../../.gitbook/assets/api-validation-gates.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/api/diagrams/Rendered/api-validation-gates.svg)

## Without a valid access token

Every request needs an access token, except the four of [US-13](US-13-REGISTER-AND-SIGN-IN.md) and the API documentation. Spring Security checks it before any controller runs, and `SecurityProblems` in `bootstrap` writes the answer:

| Status | Title | When |
|---|---|---|
| 401 | Sign In Required | The token is missing, wrong or expired. |
| 403 | Not Allowed | The user is known but may not do this. No operation uses it today. |

## Handled application exceptions

Four exception handlers, one each in `portfolio`, `marketdata`, `identity` and `shared`, map these exception types to `application/problem+json` responses using Spring `ProblemDetail`:

| Exception | Status | Title | Handler |
|---|---|---|---|
| `PortfolioNotFoundException` | 404 | Portfolio Not Found | `PortfolioExceptionHandler` |
| `HoldingNotFoundException` | 404 | Holding Not Found | `PortfolioExceptionHandler` |
| `InvalidPortfolioNameException` | 400 | Invalid Portfolio Name | `PortfolioExceptionHandler` |
| `InvalidAmountException` | 400 | Invalid Amount | `SharedExceptionHandler` |
| `InvalidQuantityException` | 400 | Invalid Quantity | `SharedExceptionHandler` |
| `InvalidTickerException` | 400 | Invalid Ticker | `SharedExceptionHandler` |
| `ConcurrencyFailureException` | 409 | Concurrent Update | `PortfolioExceptionHandler` |
| `ConflictQuantityException` | 409 | Conflict Quantity | `PortfolioExceptionHandler` |
| `InsufficientFundsException` | 409 | Insufficient Funds | `PortfolioExceptionHandler` |
| `ExternalApiException` | 503 | External API Error | `MarketDataExceptionHandler` |
| `InvalidPeriodException` | 400 | Invalid Period | `MarketDataExceptionHandler` |
| `PriceHistoryUnavailableException` | 501 | Price History Unavailable | `MarketDataExceptionHandler` |
| `InvalidUserDataException` | 400 | Invalid User Data | `IdentityExceptionHandler` |
| `InvalidCredentialsException` | 401 | Invalid Credentials | `IdentityExceptionHandler` |
| `SessionEndedException` | 401 | Session Ended | `IdentityExceptionHandler` |
| `EmailAlreadyRegisteredException` | 409 | Email Already Registered | `IdentityExceptionHandler` |

`Portfolio Not Found` is also the answer when the portfolio belongs to somebody else. [Signing in, step by step](../frontend/02-SIGNING-IN.md#two-questions-before-every-sale) explains why.

Each handler lives in the `adapter.in.web` package of its feature, or of `shared`. These handlers use the global scope of `@ControllerAdvice`. A provider failure during a purchase therefore reaches `MarketDataExceptionHandler`, which returns 503.

For example, a zero-quantity sale produces:

```json
{
  "title": "Invalid Quantity",
  "status": 400,
  "detail": "Quantity must be positive: 0"
}
```

HexaStock omits `type` in this example. [RFC 9457, Section 3.1.1](https://www.rfc-editor.org/rfc/rfc9457#section-3.1.1) assigns the default `about:blank`. [Section 4.2.1](https://www.rfc-editor.org/rfc/rfc9457#section-4.2.1) recommends the HTTP status phrase as the title in that case, here `Bad Request`. HexaStock departs from that recommendation with titles such as `Invalid Quantity`. If clients need to distinguish errors with the same status, a distinct problem type URI would give them a stable identifier. See [ADR-018](../architecture/adr/ADR-018-java-25-and-spring-boot-4.md).

`detail` comes from the exception; provider-specific messages vary. Parse the status and documented structure rather than treating every message as a permanent machine identifier.

The handlers do not handle every possible exception. Malformed JSON, missing fields, null values and unexpected infrastructure failures may follow framework handling or an unhandled-error path. Do not extend the table into a claim that all conceivable failures have this exact format.

## Why validation order matters

For a request to a protected endpoint that reaches the security filter chain, a missing or invalid access token normally leads to **401** before MVC validates the input. The HTTP server can reject malformed requests earlier.

For a purchase or sale, the controller then constructs `PortfolioId`, `Ticker` and a positive `ShareQuantity` before invoking the service. Ticker and quantity conversion failures therefore happen before the portfolio lookup.

The service then loads the portfolio, which must belong to the user, and obtains a quote before invoking the domain trade operation.

{% hint style="warning" %}

**Quote first, business rule second.** If the quote provider fails, that failure can be observed before an insufficient-funds or missing-holding check. Acceptance criteria for those business errors assume successful quote retrieval.

{% endhint %}

For cash operations, `Money` is constructed before service entry; the service looks up the portfolio before invoking the positive-amount business check. A zero amount returns **400**, title `Invalid Amount`. A missing or null `amount` returns **400** with the same title before any portfolio lookup. A blank portfolio ID returns **400**. A zero or unusable provider quote becomes **503**. If concurrent portfolio edits exhaust the retry policy, reload the portfolio after the **409** response.

Send `{"ticker":"AAPL","quantity":1.9}` to either purchases or sales. JSON decoding rejects a fractional quantity with **400** before it reaches the integer field. The request creates no trade and leaves cash and shares unchanged. The framework handles this parsing error, so clients should not depend on a particular problem title.

## Read errors as teaching evidence

A REST slice test can verify translation by making a mocked use case throw an exception. An integration test must establish the actual triggering condition. To learn the complete distinction, follow [Stage 8: trace failures](../tutorial/sellStocks/SELL-STOCK-08-ERRORS.md).

Next: [US-01: Create Portfolio](US-01-CREATE-PORTFOLIO.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
