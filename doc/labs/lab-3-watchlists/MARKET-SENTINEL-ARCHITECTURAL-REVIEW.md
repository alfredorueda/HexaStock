# Review the Market Sentinel design

This page reviews your team's [watchlist lab](LAB-3-WATCHLISTS.md), not a deployed feature: `main` has no watchlist code, workload measurements or watchlist decision records. The first section is required. The rest is optional, for teams that want to go further.

## Justify your design in your README

> **Required** · R7

Explain your design in `TEAM-README.md`, in 500 to 800 words, in three parts. Name real classes and tests from your code.

**1. The aggregate.** Which rules does your `Watchlist` guard? Name two, and the test that proves each one. Why do the alerts live inside the watchlist, and not in an aggregate of their own?

**2. The hexagon.** List your feature's ports, and for each one the adapters that implement it or call it. Take one change that touched only adapters, for example your second notification channel, and say why the core did not change. Say which architecture rules protect this boundary.

**3. The read side.**

1. **Why does the sentinel not load every watchlist?** Compare your design with a simple loop that loads every active `Watchlist` and checks each alert against a fresh price. Say what each version keeps in memory, and how many price lookups each one makes when 1,000 users watch the same ticker.
2. **What does one cycle cost?** Let *T* be the number of distinct tickers in active watchlists and *R* the number of alerts that fire. For your code, write the number of database queries, price-provider calls and notifications in one cycle for a successful cycle. Distinguish calls to the price use case, calls to the provider port, and actual network requests. State your assumptions about cache hits, retries and the number of enabled channels. Include the case *T* = 0. Use *C* for the number of enabled channels. Give separate totals for matching alerts and channel deliveries. For example, show one trace with two channels and a repeated quote served from cache. Back it with evidence: a test, a log or a query counter.
3. **When would this design stop being enough?** Name a sign you could measure, for example a cycle that lasts longer than the polling interval, and the first change you would try. Say why one shared database is enough here, and what would justify a separate read store.

{% hint style="info" %}

Good answers match the code you handed in, point to the tests that prove each claim, compare the two read designs with numbers, and back the limit with a measurement rather than a guess.

{% endhint %}

## Go further

> **Optional** · design review

These questions are not a separate graded item. Use them to deepen your answer to R7.

Separate read and write models can share one store, as yours do. CQRS needs neither events nor event sourcing; a second store adds synchronization work. Even with one store, separate queries and external effects can race.

| Requirement | Evidence to collect | Possible response |
|---|---|---|
| Fresh observations | Provider timestamps, cache age, cycle duration | A maximum quote age and a rule for stale quotes |
| Provider limits | Real request limits and cache misses | Bounded concurrency, rate limiting, retries |
| Timely detection | Cycle duration and dips missed between polls | Shorter polling, or a streaming feed if justified |
| Many matching alerts | Largest result size and notification latency | Paging, bounded dispatch, fairness across tickers |
| Several workers | Overlap and duplicate-claim tests | Partitioned work or atomic claims with recovery |
| Reliable delivery | Crash-window tests, receiver idempotency | Durable delivery intent and deduplicated retries |

Compare alternatives only against a measured bottleneck:

* One batched query for all observed tickers can replace one query per ticker. It must still apply the threshold inequality, not just match tickers.
* A materialized projection can save joins, but it needs a refresh policy and a consistency contract. Do not promise a speed-up without a benchmark.
* Paging bounds each batch, but it needs a stable order and a rule for edits made during the traversal.
* A streaming feed changes ingestion, ordering, replay and recovery. It is not simply a faster scheduler.

No fixed number of users or tickers proves an alternative necessary. Test representative alert distributions, slow providers, bursts where every alert fires, and concurrent edits.

HexaStock checks who is calling, but this lab does not check whose watchlist it is: any signed-in user can read or change any list, and the owner name is only a label. A real product would give each watchlist an owner and pass the signed-in user to every use case, as `portfolio` does ([how it works](../../frontend/02-SIGNING-IN.md#two-questions-before-every-sale)).

**Discussion:** which guarantee would you add first for your use case, and what evidence makes it more important than another optimization?

[Lab 3 overview](LAB-3-WATCHLISTS.md) · [Current architecture decisions](../../architecture/adr/README.md)
