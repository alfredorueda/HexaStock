---
description: The main lab of the first part of the course. Teams of 4 build a watchlist feature with its own hexagon.
---

# Lab 3 · Watchlists and Market Sentinel

**Before class** · Use JDK 25, start Docker and run [00 - Check my environment](../LABS.md#public-checks) from a terminal or any Java IDE with Maven support. **All ten checks pass? Stop here until class.**

**During class** · Run `./mvnw test "-Dtest=Lab3Checks"` from the repository root (on Windows, use `.\mvnw.cmd`). The optional IntelliJ IDEA shortcut for ISD is **03 - Lab 3 - Watchlists**.

On the starter, **BUILD FAILURE** with 1 pass and 9 failures is expected. Sign-in works. The missing creation route explains all nine 404s. Aim for **10/10** with the example API. Use [Lab3CycleContract.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/Lab3CycleContract.java) for the sentinel.

<!-- handout: omit -->

**Where to start.** All nine failing tests start with `POST /api/watchlists`. One missing endpoint explains all nine failures. Start with one domain test for a blank name. Once the creation endpoint validates names, rerun `invalidNames`. Those four cases should now pass.

**When to ask for help.** If 00 fails, check JDK 25 and Docker. If you are stuck, show your teacher the first error and the **Results** line. A compilation error means the tests could not start.

<details>

<summary>Lab 3 · Why do nine tests report 404?</summary>

| Method | Cases | What it checks once creation works |
| --- | --- | --- |
| `invalidNames` | 4 | Missing or blank names must return 400. |
| `lifecycleAndIdempotentActivation` | 1 | Read, deactivate, reactivate and delete a watchlist. |
| `uniquenessAndBothRemovalRoutes` | 1 | Reject duplicate alerts and support both ways to remove them. |
| `validationAndRounding` | 1 | Validate the ticker and round the threshold. |
| `twoEdits` | 2 | Preserve distinct alerts and reject a concurrent duplicate. |

If your team uses different routes or field names, adapt the examples to your documented API and keep the same checks.

</details>

<details>

<summary>Using IntelliJ IDEA in class? Find the optional Run shortcut</summary>

![Expand All Configurations beside the green Run button and select 03](../../../.gitbook/assets/intellij-lab-runs.jpg)

Open [Lab3Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab3Checks.java) and use the green arrow beside one method to run or debug it. [Public checks and terminal commands](../LABS.md#public-checks).

</details>

<!-- handout: end-omit -->

<!-- Teachers: to move an item between Required and Optional, edit its label line
     ("> **Required** · R3" or "> **Optional** · O1") and its row in the table below. -->

This is the third lab, and the main software architecture lab of the first part of the course. The second part of the course is about microservices. **Teams of 4, two to three weeks.** Users keep watchlists of price alerts. A *market sentinel* checks prices on a schedule and sends a notification when an alert fires. An alert never buys anything.

{% hint style="warning" %}

**Status: lab statement.** `main` does not contain a watchlist feature: your team builds it. Class and port names on these pages are suggestions that keep teams comparable. The behavior and the tests are what count.

{% endhint %}

**Use fictional data.** The owner name is a label. Any signed-in user who knows the list ID can edit it in this simulation. Use only local notification recipients. No real account, mail service or paid provider is required.

Prerequisites: the [sell-stock tutorial](../../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md), the [architecture map](../../architecture/ARCHITECTURE-MAP.md), [dependency inversion](../../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md), [adapter contract tests](../../tutorial/testing/02-ADAPTER-CONTRACTS.md) and basic SQL joins.

## Required and optional work

Every section starts with a label line, for example **Required · R3**. Required items are the core of the lab. Optional items count only on top of a working core; they never replace it.

| Item | What you build | Label | Effort | Page |
|---|---|---|---|---|
| R1 | Watchlist aggregate, several alerts per ticker, domain tests | **Required** | about 10 h | [1](01-WATCHLIST-COMMANDS.md) |
| R2 | REST API with ProblemDetail errors | **Required** | about 8 h | [1](01-WATCHLIST-COMMANDS.md) |
| R3 | Market sentinel: threshold alerts, light read side, scheduler | **Required** | about 10 h | [2](02-DETECTION-AND-PORTS.md) |
| R4 | Notifications: a log adapter plus a second channel | **Required** | about 8 h | [2](02-DETECTION-AND-PORTS.md) |
| R5 | MySQL persistence, read queries, indexes, mongodb profile | **Required** | about 12 h | [3](03-PERSISTENCE-AND-TESTS.md) |
| R6 | Domain, service, contract, REST and architecture tests | **Required** | about 12 h | [1](01-WATCHLIST-COMMANDS.md), [2](02-DETECTION-AND-PORTS.md), [3](03-PERSISTENCE-AND-TESTS.md) |
| R7 | Design justification in the team README | **Required** | about 3 h | [Review](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md) |
| R8 | Team plan, git history and hand-in | **Required** | about 3 h | [Team](TEAM-PLAN-AND-HAND-IN.md) |
| O1 | Percentage-drop alerts | **Optional** | about 10 h | [4](04-PROGRESSIVE-EXTENSIONS.md) |
| O2 | Cooldown and delivery state | **Optional** | about 14 h | [4](04-PROGRESSIVE-EXTENSIONS.md) |
| O3 | MongoDB adapters | **Optional** | about 12 h | [3](03-PERSISTENCE-AND-TESTS.md) |
| O4 | Query plans with EXPLAIN | **Optional** | about 4 h | [3](03-PERSISTENCE-AND-TESTS.md) |

Efforts are rough person-hours for the whole team. The required core is about 66 hours for the team, or 16 to 17 hours per student. Start with the [team plan](TEAM-PLAN-AND-HAND-IN.md).

## Learning objectives

The lab practices the two ideas of the first part of the course on a feature your team builds from scratch, and meets a case they do not cover alone:

* **Domain-driven design.** A `Watchlist` aggregate guards its rules every time a user changes it.
* **Hexagonal architecture.** The watchlist is a new feature with its own hexagon: REST, the scheduler, MySQL and the notification channels reach its core only through ports.
* **When the domain does not fit in memory.** The sentinel checks every alert every minute, so it cannot load every watchlist into memory. It needs another pattern for reading: it asks the database only for the rows it needs, through its own query port. Both sides share one database, without events or a second store. This is a light form of CQRS.

This read side follows the design Alfredo Rueda wrote for the first version of this page.

## Where the code goes

A watchlist is a new **feature**, next to `portfolio`, `marketdata` and `identity`, with a hexagon inside (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)):

![The proposed watchlist feature uses marketdata only through GetStockPriceUseCase](../../../.gitbook/assets/watchlist-feature-map.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-feature-map.svg)

```text
watchlist/
├── domain/                         Watchlist, WatchlistId, AlertEntry
├── application/
│   ├── port/in/                    command and read use cases, MarketSentinelUseCase
│   ├── port/out/                   WatchlistRepositoryPort, WatchlistQueryPort, NotificationPort,
│   │                               and what they carry: the query row and the signal
│   └── service/                    the use-case implementations
└── adapter/
    ├── in/web/                     REST controller and its error handler
    ├── in/scheduler/               the polling scheduler
    └── out/
        ├── persistence/jpa/        repository and query adapters (MySQL)
        ├── persistence/mongodb/    the same two adapters (optional, O3)
        ├── notification/log/       log adapter
        └── notification/<channel>/ your second channel
```

Before you start:

1. Get prices only through `marketdata`'s public contract, `GetStockPriceUseCase`. Rule 9 fails if you use `StockPriceProviderPort` or a provider adapter.
2. Wire the new services with `@Bean` methods in `SpringAppConfig` (`bootstrap`).
3. Add the new `watchlist` packages to rule 12's list in `ArchitectureRules`, one line per layer, as for the other features: a single line for the whole of `watchlist` would let classes outside the layers escape the other rules. Add each one to `ArchitectureCoverageTest` together with its first class: that test fails while a package is empty. Rules 9 and 10 check the new feature automatically. Rule 14 is only about `portfolio`, so your use cases do not need a `UserId`.
4. Run `./mvnw test -Dgroups=architecture` (05) often. Code that uses a forbidden class still compiles; these tests catch it.
5. Leave `SecurityConfig` as it is. It closes every new route to anyone who has not signed in; page 1 shows how to [call and test your routes](01-WATCHLIST-COMMANDS.md#call-your-routes).

## Attribution

The alert ideas in this lab (several alerts per ticker, percentage drops and cooldowns) were inspired by [Stock Alarm's *How to Set Stock Price Alerts*](https://pro.stockalarm.io/blog/how-to-set-stock-price-alerts), contributed by Lluna de Gea. The engineering contracts in this lab are teaching proposals, not recommendations for an investment strategy.

## Special Acknowledgment

This lab benefited from the proactive contribution of **Lluna de Gea** (LinkedIn: [https://www.linkedin.com/in/lluna-de-gea/](https://www.linkedin.com/in/lluna-de-gea/)).

Lluna worked on this project with seriousness and dedication, completing the assigned work with a level of commitment that went well beyond the scope set by the professor. Her engagement with the subject was genuine and sustained throughout.

Most notably, she independently identified and recommended the article [_How to Set Stock Price Alerts_](https://pro.stockalarm.io/blog/how-to-set-stock-price-alerts) published by Stock Alarm Pro. That recommendation proved directly valuable: it provided the conceptual foundation for the alert-design practices in this lab, from several alerts per ticker to percentage drops and cooldowns. Without her initiative, that dimension of the lab would not exist in its current form.

Proactive contributions of this kind — where a student brings external knowledge into the learning process and improves the shared resource for everyone — are precisely what make a course richer. They deserve to be recognized explicitly.

[The three labs](../LABS.md) · Previous: [Lab 2 · Lot selection policies](../lab-2-lot-selection/LAB-2-LOT-SELECTION.md) · Next: [plan the team work and the hand-in](TEAM-PLAN-AND-HAND-IN.md)
