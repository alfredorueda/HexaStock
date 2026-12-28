# 2. Detect alerts and notify

**Goal:** run one sentinel cycle through ports, and send every fired alert through channels the core does not know.

## The market sentinel

> **Required** · R3

| Port | Responsibility |
|---|---|
| `MarketSentinelUseCase` (`watchlist` port.in) | Run one cycle; the scheduler calls it |
| `WatchlistQueryPort` (`watchlist` port.out) | The two read queries below |
| `GetStockPriceUseCase` (`marketdata`, existing) | Prices for a set of tickers |
| `NotificationPort` (`watchlist` port.out) | Send one signal |

The sentinel **never loads a `Watchlist`**. It reads small rows shaped for detection through `WatchlistQueryPort`, a port separate from `WatchlistRepositoryPort`. Both ports use the same database.

### One cycle in three steps

1. Ask the query port for the **distinct tickers that have at least one alert in an active watchlist**. Stop if there are none.
2. Get the prices of those tickers with **one** call to `GetStockPriceUseCase.getPrices`.
3. For each ticker, ask the query port for the **alerts that fire at the observed price**: alerts of active watchlists whose threshold is at or above that price. Turn each row into a signal and send it.

A signal carries the watchlist ID, owner and list names, ticker, threshold, observed price and observation time. Make it a validated signal: build it from a query row and a quote, and reject missing values or two different tickers. Rule 10 forbids watchlist adapters from using `marketdata` types, so copy the price and the time into the signal.

The two query methods only read. The sentinel use case as a whole has an effect: it sends notifications.

![A cycle reads active tickers, fetches quotes and signals each matching alert.](../../../.gitbook/assets/read-market-sentinel-detection-flow.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/market-sentinel-detection-flow.svg)

The scheduler lives in `watchlist/adapter/in/scheduler` and keeps the Spring scheduling annotations. Read its interval from a property such as `watchlist.sentinel.interval`, and switch it off in tests. Enable scheduling explicitly with `@EnableScheduling` on a configuration class in `bootstrap`. For example, use `@Scheduled(fixedDelayString = "${watchlist.sentinel.interval}")` on the inbound adapter and configure `watchlist.sentinel.interval=5s` for a demonstration. Make scheduler registration conditional on `watchlist.sentinel.enabled=true` and keep it off in automated tests. Without O3, disable the entire feature under `mongodb`. Prove a cycle runs in the enabled application. Test cycle logic directly with a fixed clock and fakes, without waiting for wall time.

{% hint style="info" %}

`getPrices` asks the provider for one ticker after another; it is not one remote request. If one ticker fails, the whole call fails: there is no partial result. Test that behavior. Quotes can also come from a five-minute cache, so a one-minute interval does not mean one-minute-old prices.

{% endhint %}

## Notifications through two channels

> **Required** · R4

The core sends each signal through `NotificationPort` and never knows where it goes. Build two adapters:

1. A **log adapter** in `notification/log` that writes one line per signal.
2. A **second channel of your choice** in `notification/<channel>`: for example email, a webhook or a chat bot.

Configuration selects one channel or both, for example `watchlist.notification.channels=log,email`. Switching channels must not change a single line of the domain, the application services or the service test. With both channels on, give the service a list of `NotificationPort`, or a small composite that knows only the port: rule 6b forbids one adapter package from using another. Put that composite in `notification` itself, next to the packages of the channels.

Read passwords and tokens from environment variables; never commit them. Test the second adapter against a local stub, such as a fake mail server or a local HTTP server (see [adapter contract tests](../../tutorial/testing/02-ADAPTER-CONTRACTS.md)), never a real account. Decide what happens when one channel fails, and test it.

## A deterministic service test

> **Required** · R6

Test one cycle with fakes for the query port, the price use case and the notification port. The fake query port knows active AAPL alerts at 150, 140 and 130, and no active GOOGL alert. The fake price for AAPL is 145. Assert that:

* Only AAPL is quoted, once in the cycle.
* The second query receives the observed price 145.
* Exactly the 150 alert is notified, with the right ticker, price and observation time.
* A second cycle sends the same notification again: the core detects a condition, not a crossing.
* A price failure sends no notification. Also simulate two active tickers where the second lookup fails. Check that the first produces no partial notification.
* A list deactivated between the two queries contributes no signal. Test log only, the second channel only and both together, including one unavailable channel.

Also test a price equal to the threshold, no active alerts (no price call at all) and a price that fires every alert.

**Checkpoint:** a price dipped below the threshold between two polls but was above it at both. Can the sentinel see it?

![An illustrative price dips below 140 between two polls; every observed quote is above 140](../../../.gitbook/assets/read-watchlist-missed-between-polls.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-missed-between-polls.svg)

## See a signal arrive

> **Required** · R3, R4

The tests switch the scheduler off, so look at it once in the running application:

1. Start with `jpa,mockfinhub`, both channels on and a short interval, for example five seconds.
2. Create a watchlist and add an alert for AAPL at 1001. The prices of `mockfinhub` stay between 10 and 1000, so this alert fires in every cycle.
3. Find the signal in the log and in the local second channel. Deactivate the watchlist and check that no new signals start on the next full cycle. Set a time limit so a missing scheduler is visible.

[Previous: commands and API](01-WATCHLIST-COMMANDS.md) · Next: [persist, query and verify](03-PERSISTENCE-AND-TESTS.md).
