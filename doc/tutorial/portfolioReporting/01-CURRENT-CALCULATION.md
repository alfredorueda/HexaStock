# 1. Calculate one holdings report

**Outcome:** explain a report without confusing all historical purchases with shares still owned.

## Start with an example

A portfolio buys 10 shares at $100, then 5 at $120. It sells 12 shares at $130 using FIFO. The current quote is $125.

| Metric | Calculation | Result |
|---|---|---|
| Total purchased quantity | 10 + 5 | 15 |
| Remaining quantity | 15 − 12 | 3 |
| Average historical purchase price | (10 × 100 + 5 × 120) / 15 | $106.67 |
| Realized gain | 12 × 130 − (10 × 100 + 2 × 120) | $320.00 |
| Unrealized gain | 3 × (125 − 120) | $15.00 |

Average historical purchase price is **not** the cost basis per remaining share. The three remaining shares belong to the second lot at $120. Multiplying the rounded historical average by the remaining quantity would therefore give the wrong unrealized gain.

![The 3 shares left cost $120, not the $106.67 average: unrealized gain $15.00, not $54.99](../../../.gitbook/assets/reporting-remaining-cost.png)

[Open the full-size chart (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/portfolioReporting/diagrams/Rendered/reporting-remaining-cost.svg)

## Follow the current implementation

![Current report: load, quote, calculate](../../../.gitbook/assets/approachA-sequence.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/portfolioReporting/diagrams/Rendered/approachA-sequence.svg)

`ReportingService.getHoldingsPerformance()` performs these steps inside its application transaction:

1. Load the portfolio or throw `PortfolioNotFoundException`.
2. Load all its transactions through `TransactionPort`.
3. Collect tickers from its holdings and ask market data for their quotes with `GetStockPriceUseCase.getPrices(...)`.
4. Keep only the price of each quote, as a `Map<Ticker, Price>`.
5. Pass portfolio, transactions and that price map to `HoldingPerformanceCalculator`.
6. Return domain results; the REST adapter creates response DTOs.

`GetStockPriceUseCase` is market data's public contract, so the portfolio feature never sees a provider adapter. Inside market data, `getPrices` calls the provider port once per ticker, in sequence. Sequential execution alone does not enforce a requests-per-minute quota.

The Finnhub and Alpha Vantage adapters cache quotes by ticker with a five-minute expiry after write. Here `getPrices` makes one call per ticker through the Spring proxy. A later report or sale can reuse a quote if the entry is still present. The demonstration adapters have no cache.

{% hint style="warning" %}

**A classic Spring trap.** Before issue #50, the set of tickers went to a default method inside the adapter, which then called its own cached method. That internal call bypassed the proxy, so quotes requested through this path missed the cache. `StockPriceCacheTest` repeats a call to `getPrices` for the same two tickers and verifies one request per ticker against WireMock. It tests the quote lookup used by the report.

{% endhint %}

{% hint style="info" %}

**Batch quotes as an alternative.** If the provider offers bulk quotes, the service could collect cache misses and request them together. The current provider port accepts one ticker. Adding a batch operation would change that port and its implementations. The portfolio feature could keep calling the same market data use case.

{% endhint %}

## What the calculator does

A `LinkedHashMap<Ticker, TickerAccumulator>` stores three totals per historical stock ticker: purchased quantity, purchased cost, and realized gain. One pass over transactions updates them. Cash transactions have a null ticker and are skipped.

For each ticker, a second loop combines those totals with the holding's remaining lots and the supplied price. The domain returns `List<HoldingPerformance>`, not a web DTO list. Average purchase price is divided to scale 2 using `HALF_UP`; this is different from `HALF_EVEN`, often called banker's rounding.

Let T be transaction count, K distinct stock tickers in history, and L the remaining lots visited while calculating results. The transaction scan is O(T); the calculator alone is O(T + K + L), assuming usual map access costs and bounded numeric sizes. Accumulators and results add O(K) space. Inputs have already been loaded and consume additional memory.

## Empty holdings and missing prices

Selling the last share removes depleted lots but retains the holding. A historical ticker can therefore still appear in the report, with zero remaining quantity and the realized gain of its sales.

The calculator supplies zero current price and unrealized gain when a ticker is absent from the supplied price map. That local fallback does **not** mean the HTTP report catches provider failures. The service does not catch `ExternalApiException`; `MarketDataExceptionHandler` maps it to 503. Distinguish a unit-test input with a missing map entry from a failed external request.

## Checkpoint

Change the quote in the example to $110. Remaining quantity and realized gain stay the same; unrealized gain becomes −$30.00. Explain why average purchase price also stays the same.

Run the [domain test route](../sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) before inspecting database performance.

Next: [measure the request](02-MEASUREMENT.md). [Chapter index](HOLDINGS-PERFORMANCE-AT-SCALE.md).
