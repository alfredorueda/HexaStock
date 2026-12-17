# Watchlists and Market Sentinel

Build a small price-alert system in stages. An alert reports that a user-defined condition matched an observed price; it does not execute a trade or establish that buying is advisable.

{% hint style="warning" %}

**Status: proposed student extension.** `main` implements portfolios, trading, and reporting. It does not implement the watchlist classes, scheduler, endpoints, or persistence described here. Names introduced in these lessons are design proposals, not existing APIs.

{% endhint %}

Prerequisites: [sell-stock tutorial](../sellStocks/SELL-STOCK-TUTORIAL.md), [dependency inversion](../DEPENDENCY-INVERSION-STOCK-SELLING.md), and basic SQL joins.

<table data-view="cards">
<thead>
<tr>
<th></th>
<th></th>
<th></th>
<th data-hidden data-card-target data-type="content-ref"></th>
</tr>
</thead>
<tbody>
<tr>
<td><strong>1. Model watchlist commands</strong></td>
<td>Level 1, required: aggregate rules and unit tests.</td>
<td>45–60 min</td>
<td><a href="01-WATCHLIST-COMMANDS.md">01-WATCHLIST-COMMANDS.md</a></td>
</tr>
<tr>
<td><strong>2. Detect threshold matches</strong></td>
<td>Level 1, required: a service tested through ports.</td>
<td>45–60 min</td>
<td><a href="02-DETECTION-AND-PORTS.md">02-DETECTION-AND-PORTS.md</a></td>
</tr>
<tr>
<td><strong>3. Persist and verify</strong></td>
<td>Level 1, required: adapter contracts and query tests.</td>
<td>45–60 min</td>
<td><a href="03-PERSISTENCE-AND-TESTS.md">03-PERSISTENCE-AND-TESTS.md</a></td>
</tr>
<tr>
<td><strong>4. Extend alert behavior</strong></td>
<td>Levels 2–5, optional: pick one extension with explicit semantics.</td>
<td>45–60 min</td>
<td><a href="04-PROGRESSIVE-EXTENSIONS.md">04-PROGRESSIVE-EXTENSIONS.md</a></td>
</tr>
<tr>
<td><strong>Design review</strong></td>
<td>Evidence for reliability and scale decisions.</td>
<td>Advanced</td>
<td><a href="MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md">MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md</a></td>
</tr>
</tbody>
</table>

Stages 1–3 form the required Level 1 assignment. Complete and demonstrate them before selecting an extension. Level 1 is accepted when its invariants, deterministic examples, adapter mapping and deliberately repeatable console notifications are tested (see the [review rubric](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md#review-rubric)). The times are planning estimates, not completion deadlines.

## Learning objective

Use one model to protect watchlist edits and a smaller projection to detect matching alerts. Both can share a database. Separate command and query models do not require event sourcing or separate stores; adopting them should solve a concrete modeling or query need.

The design begins with a single scheduler and console notifications. It intentionally allows repeated matches across cycles. Reliable user-facing delivery needs further decisions, developed in stage 4 and the design review.

## Where the code goes

A watchlist is a new **feature**, next to `portfolio` and `marketdata`, with a hexagon inside (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)):

![The proposed watchlist feature uses marketdata only through GetStockPriceUseCase](../../../.gitbook/assets/watchlist-feature-map.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/watchlists/diagrams/Rendered/watchlist-feature-map.svg)

```text
watchlist/
├── domain/                     Watchlist, WatchlistId, AlertEntry
├── application/
│   ├── port/in/                command use cases, MarketSentinelUseCase
│   ├── port/out/               WatchlistRepositoryPort, WatchlistQueryPort, NotificationPort
│   └── service/                the use-case implementations
└── adapter/
    ├── in/web/                 REST controller (if you expose endpoints)
    ├── in/scheduler/           the polling scheduler
    └── out/
        ├── persistence/jpa/    repository and query adapters
        └── notification/       console adapter
```

Before you start:

1. Get prices only through `marketdata`'s public contract, `GetStockPriceUseCase`. Rule 9 fails if you use `StockPriceProviderPort` or a provider adapter.
2. Wire the new services with `@Bean` methods in `SpringAppConfig` (`bootstrap`).
3. Add the new `watchlist` packages to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 9 and 10 check the new feature automatically.
4. Run `./mvnw test -Dgroups=architecture` often. A wrong import still compiles; these tests catch it.

Start with [stage 1: model watchlist commands](01-WATCHLIST-COMMANDS.md).

## Attribution

The progressive alert ideas were inspired by Stock Alarm's *How to Set Stock Price Alerts*, contributed by Lluna de Gea. The engineering contracts in these lessons are teaching proposals, not recommendations for an investment strategy.

## Special Acknowledgment

This tutorial benefited from the proactive contribution of **Lluna de Gea** (LinkedIn: [https://www.linkedin.com/in/lluna-de-gea/](https://www.linkedin.com/in/lluna-de-gea/)).

Lluna worked on this project with seriousness and dedication, completing the assigned exercises with a level of commitment that went well beyond the scope set by the professor. Her engagement with the subject was genuine and sustained throughout.

Most notably, she independently identified and recommended the article [_How to Set Stock Price Alerts_](https://pro.stockalarm.io/blog/how-to-set-stock-price-alerts) published by Stock Alarm Pro. That recommendation proved directly valuable: it provided the conceptual foundation for the progressive alert-design best practices integrated into Levels 2 through 5 of this tutorial. Without her initiative, that dimension of the tutorial would not exist in its current form.

Proactive contributions of this kind — where a student brings external knowledge into the learning process and improves the shared resource for everyone — are precisely what make a course richer. They deserve to be recognised explicitly.


[Book home](../../BOOK-HOME.md)
