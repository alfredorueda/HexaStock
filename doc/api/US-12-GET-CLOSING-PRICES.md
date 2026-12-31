# US-12: Get Closing Prices

**Purpose:** Read what a share was worth when the market closed on each day of a period.

**Endpoint:** `GET /api/stocks/{symbol}/closing-prices?from={date}&to={date}`. The default local base URL is `http://localhost:8081`.

## Request example

```http
GET /api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05
```

## Acceptance criteria

The criterion identifiers are stable. Read these alongside the [error contract](ERRORS.md).

- **US-12.AC-1:** For a valid symbol and period with available data, return **200 OK** with `date` and `price` for each available close, oldest first. Both boundaries are inclusive when a close exists on that date.
- **US-12.AC-2:** If `from` has no close, include the latest earlier close found in the preceding ten calendar days. For Sunday, January 4, 2026, the first price in the demo is Friday’s, January 2. Later gaps have no entry.
- **US-12.AC-3:** A period that ends before it starts, or that lasts 30 years or more, returns **400**, title `Invalid Period`.
- **US-12.AC-4:** When the price provider does not support price history, the answer is **501**, title `Price History Unavailable`.
- **US-12.AC-5:** When the provider supports history but returns no close on `from` or in the ten preceding days, the answer is **503**, title `External API Error`.

## Response example

```json
[
  { "date": "2026-01-02", "price": 219.76 },
  { "date": "2026-01-05", "price": 219.67 }
]
```

## Details and limits

These example dates are a Friday and a Monday. The demo generates synthetic US dollar prices on weekdays at 21:00 UTC, up to the current instant. It does not model exchange holidays or daylight saving time.

{% hint style="info" %}

**Try it with `demomarket`.** It is the only price provider that knows past prices, and it always gives the same ones: you will receive the two prices above. [Start it](../frontend/FRONTEND.md#start-it) shows the command.

{% endhint %}

Here **501** describes an unsupported feature of the active provider. **503** can also mean missing data for the requested period. Retrying the same dates may still fail.

An invalid symbol returns **400**, title `Invalid Ticker`. Dates have the form `2026-01-02`. Spring rejects a missing or malformed date before the controller runs: also **400**, but with no guarantee of a particular `title`.

## Trace to the code

`StockRestController.getClosingPrices` → `GetClosingPricesService.getClosingPrices` → `ClosingPriceProviderPort.fetchClosingPrices`. Two adapters implement the port: `DemoMarketStockPriceAdapter`, and `NoClosingPricesAdapter` for all the other profiles.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/get-closing-prices.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [US-13: Register and Sign In](US-13-REGISTER-AND-SIGN-IN.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
