# 2. Detect threshold matches through ports

**Goal:** implement and test one polling cycle with deterministic quotes. All watchlist-specific types below are proposed.

## Separate queries from effects

The detection service coordinates three capabilities:

| Port | Responsibility |
|---|---|
| Proposed `WatchlistQueryPort` (`watchlist` port.out) | Distinct active tickers and matching alert projections |
| Existing `GetStockPriceUseCase` (`marketdata` public contract) | Observed stock prices |
| Proposed `NotificationPort` (`watchlist` port.out) | Deliver a signal to a console adapter in Level 1 |

Prices come from another feature, so use its public contract, `GetStockPriceUseCase`, just as `portfolio` does. Using `StockPriceProviderPort` directly breaks rule 9.

A scheduler is an inbound adapter (`watchlist/adapter/in/scheduler`) calling a proposed `MarketSentinelUseCase`. Keep Spring scheduling annotations in the adapter and construct the application service in `SpringAppConfig` (`bootstrap`).

The query methods read data without loading full aggregates. **The complete detection use case has effects:** it sends notifications. Calling it a pure query would obscure those effects, even before introducing persisted delivery state.

## One Level 1 cycle

1. Find distinct tickers in active watchlists. Stop if none exist.
2. Fetch one quote per distinct ticker through `GetStockPriceUseCase.getPrices(...)`.
3. For each quote, query active alerts with `threshold_price >= currentPrice`.
4. Create a signal containing the watchlist identity, owner/list labels, ticker, threshold, observed price, and observation time.
5. Send each signal to the console adapter.

`getPrices(Set<Ticker>)` asks the provider port for one ticker after another. It is **not one remote batch request**. An exception aborts collection; `GetStockPriceService.getPrices` does not return a partial map of successful quotes. For Level 1, test and document this fail-fast behavior. Partial success requires a deliberate new contract and tests, not silent assumptions.

Place projection and signal transport records with application contracts. If `BuySignal.from(TriggeredAlertView, StockPrice)` is used, keeping both application-owned avoids making the domain depend on an application projection. Rule 10 also forbids watchlist adapters from using `marketdata` types, so copy the observed `Price` and time into the signal instead of handing a `StockPrice` to the console adapter. Validate matching tickers and required values in a constructor or validated factory with controlled construction paths; a public record constructor remains callable even when a static factory exists.

`StockPrice` exposes `ticker()`, `price()`, and `time()` (`Instant`). It has no previous-close field. A quote can come from the five-minute cache, and the provider's own quote can already be older. Decide what age is acceptable before treating the result as current; a one-minute polling interval does not imply one-minute quote freshness.

![Proposed detection cycle](../../../.gitbook/assets/market-sentinel-detection-flow.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/watchlists/diagrams/Rendered/market-sentinel-detection-flow.svg)

## A deterministic service test

Use active AAPL alerts at 150, 140, and 130 and an inactive watchlist containing GOOGL. Return AAPL at 145 from a fake `GetStockPriceUseCase`. Assert that:

* Only AAPL is requested, once for the cycle.
* The query receives the observed price 145.
* Exactly the 150 alert is notified, with the correct ticker and observation time.
* A second cycle can produce the same notification: Level 1 is condition matching, not threshold-crossing detection.
* A provider exception prevents notification in this fail-fast cycle.

Also test equality at the threshold, no active alerts, all thresholds matched, and notification failure. In the simple synchronous loop, an uncaught notification exception stops the remaining cycle, not merely the current ticker.

**Checkpoint:** a quote was below the threshold between polls but above it at both observations. The polling design cannot guarantee detection of that transient match.

![An illustrative price dips below 140 between two polls; every observed quote is above 140](../../../.gitbook/assets/watchlist-missed-between-polls.png)

[Open the full-size chart (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/watchlists/diagrams/Rendered/watchlist-missed-between-polls.svg)

[Previous: commands](01-WATCHLIST-COMMANDS.md) · Next: [persist and verify](03-PERSISTENCE-AND-TESTS.md).
