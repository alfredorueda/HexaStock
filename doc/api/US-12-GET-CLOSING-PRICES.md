# US-12: Get Closing Prices

**Purpose:** Read what a share was worth when the market closed on each day of a period.

**Endpoint:** `GET /api/stocks/{symbol}/closing-prices?from={date}&to={date}`. The default local base URL is `http://localhost:8081`.

## Request example

```http
GET /api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05
```

## Acceptance criteria

The criterion identifiers are stable. Read these alongside the [error contract](../stock-portfolio-api-specification.md#1-global-error-contract).

- **US-12.AC-1:** A valid symbol and period return **200 OK** with one entry per trading day, oldest first. Each entry has `date` and `price`. The days `from` and `to` are included.
- **US-12.AC-2:** When `from` is a day without trading, the first entry is the last close before it. From Sunday, January 4, 2026, the first price is the one of Friday, January 2.
- **US-12.AC-3:** A period that ends before it starts, or that lasts 30 years or more, returns **400**, title `Invalid Period`.
- **US-12.AC-4:** When the price provider has no past prices, the answer is **501**, title `Price History Unavailable`.
- **US-12.AC-5:** When the provider does not know the price at the start of the period, the answer is **503**, title `External API Error`.

## Response example

```json
[
  { "date": "2026-01-02", "price": 219.76 },
  { "date": "2026-01-05", "price": 219.67 }
]
```

## Details and limits

The dates in the example are a Friday and a Monday: the weekend has no entry. Prices are in US dollars.

{% hint style="info" %}

**Try it with `demomarket`.** It is the only price provider that knows past prices, and it always gives the same ones: you will receive the two prices above. [Start it](../frontend/FRONTEND.md#start-it) shows the command.

{% endhint %}

Why 501 and not 503? A 503 may work later. A 501 will not, until the application runs with another provider.

An invalid symbol returns **400**, title `Invalid Ticker`. Dates have the form `2026-01-02`. Spring rejects a missing or malformed date before the controller runs: also **400**, but without a `title`.

## Trace to the code

`StockRestController.getClosingPrices` → `GetClosingPricesService.getClosingPrices` → `ClosingPriceProviderPort.fetchClosingPrices`. Two adapters implement the port: `DemoMarketStockPriceAdapter`, and `NoClosingPricesAdapter` for all the other profiles.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/get-closing-prices.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [US-13: Register and Sign In](US-13-REGISTER-AND-SIGN-IN.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
