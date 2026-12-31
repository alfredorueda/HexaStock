# US-11: Get Value History

**Purpose:** See what a portfolio was worth at the end of every day.

**Endpoint:** `GET /api/portfolios/{id}/value-history`. The default local base URL is `http://localhost:8081`.

## Request example

```http
GET /api/portfolios/550e8400-e29b-41d4-a716-446655440000/value-history
```

## Acceptance criteria

The criterion identifiers are stable. Read these alongside the [error contract](ERRORS.md).

- **US-11.AC-1:** A portfolio with transactions returns **200 OK** with one entry per calendar day, oldest first, from the first transaction to yesterday. Each entry has `date`, `value` and `netDeposits`.
- **US-11.AC-2:** Deposit 1000.00 on Thursday and buy 5 shares at 100.00 on Friday. If the share closes at 100.00 on Friday and at 112.00 on Monday, `value` is 1000.00 until Sunday and 1060.00 on Monday.
- **US-11.AC-3:** A deposit or a withdrawal changes `value` and `netDeposits` by the same amount, so it never looks like a gain or a loss.
- **US-11.AC-4:** A portfolio without transactions before today returns **200 OK** with `[]`.
- **US-11.AC-5:** An unknown non-blank portfolio ID returns **404**, title `Portfolio Not Found`.

## Response example

```json
[
  { "date": "2026-01-01", "value": 1000.00, "netDeposits": 1000.00 },
  { "date": "2026-01-02", "value": 1000.00, "netDeposits": 1000.00 },
  { "date": "2026-01-03", "value": 1000.00, "netDeposits": 1000.00 },
  { "date": "2026-01-04", "value": 1000.00, "netDeposits": 1000.00 },
  { "date": "2026-01-05", "value": 1060.00, "netDeposits": 1000.00 }
]
```

## Details and limits

The example is AC-2, requested on Tuesday, January 6, 2026. The gain on Monday is `value − netDeposits` = 60.00.

| Field | Meaning |
|---|---|
| `date` | A calendar day, in the time zone of the server. |
| `value` | Cash plus shares at their closing price. A day without trading uses the last close before it. |
| `netDeposits` | Money put in until that day, minus money taken out. |

The service stops at yesterday in the server’s time zone, even if today’s market has already closed. Nothing is stored day by day: the list is calculated from the transactions and the [closing prices](US-12-GET-CLOSING-PRICES.md). In the front end, it draws the chart [*Value over time*](../frontend/01-SCREENS-AND-USE-CASES.md).

{% hint style="warning" %}

**Past prices need the `demomarket` profile.** With any other price provider, a portfolio that bought shares before today returns **501**, title `Price History Unavailable`. A portfolio with no purchases before today needs no quotes. Selling every share does not remove the need for historical prices.

{% endhint %}

## Trace to the code

`PortfolioRestController.getValueHistory` → `ValueHistoryService.getValueHistory` → `GetClosingPricesUseCase.getClosingPrices`, then `ValueHistoryCalculator.closingValues` in the domain.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/get-value-history.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [US-12: Get Closing Prices](US-12-GET-CLOSING-PRICES.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
