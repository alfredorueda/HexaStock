# 3. Persist, query and verify

**Goal:** store the aggregate and answer the two read queries in MySQL, then prove both adapters with contract tests.

## Tables, queries and indexes

> **Required** · R5

Use a `watchlist` table and child `alert_entry` rows. Match the watchlist ID and foreign key types. For UUID strings use `VARCHAR(36)` on both sides. Use a bounded ticker and a decimal threshold with scale two. Choose a precision that covers your documented range and validate it before storage.

Enforce `UNIQUE(watchlist_id, ticker, threshold_price)` in addition to the aggregate check. Test a second save that retains existing alerts. Replacing all children can schedule inserts before deletes and cause a false duplicate.

**Two users can edit the same list at the same time.** Without protection, both load the same list and the second save can undo the first one. Choose a lock or a version, and justify your choice.

For the locking option, acquire a write lock (`PESSIMISTIC_WRITE`) on the parent before reading the state used to decide the edit. Keep the read, business decision and save in one transaction. Follow the same protocol for every writer.

For the version option, prove that a stale edit is detected even if only child rows change. Retry a transient conflict by starting a new transaction, reading fresh data and applying the command again with a bounded retry policy: HexaStock already has one, `@RetryOnWriteConflict` ([stage 7](../../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md#mongodb-detect-conflicts-and-retry)). Check which exceptions your adapter actually produces. A unique constraint can reject a duplicate before a version check. Handle that duplicate as a business conflict. On a versioned parent, `PESSIMISTIC_FORCE_INCREMENT` combines a pessimistic lock with a forced version increment. It is not a purely optimistic strategy.

Coordinate two independent transactions with a bounded wait. Commit the successful changes. For two simultaneous additions of the same alert, expect one creation (201) and one duplicate response (409), with one stored alert. For two distinct alerts, both must survive. Read back the committed result in a fresh transaction.

![The parent ID and child foreign key use VARCHAR(36). The combination of list, ticker and threshold must be unique](../../../.gitbook/assets/watchlist-schema.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-schema.svg)

The repository adapter saves and loads whole aggregates. The query adapter answers two questions, and neither builds a `Watchlist`:

1. **Which tickers must we price?** Return each ticker once if at least one alert of an **active** watchlist uses it. Inactive lists do not count. Why: the sentinel asks for one price per ticker, however many users watch it.
2. **Which alerts fire at this price?** Given a ticker and an observed price, return one row per alert of an **active** watchlist with that ticker and a threshold **at or above** the price. Each row holds what a signal needs: watchlist ID, owner, list name, ticker and threshold. Why: the database does the filtering, so only alerts that really fire reach Java. The active check is repeated because a list can be deactivated between the two queries.

Declare indexes in the JPA mapping, because Hibernate creates the schema here. Look at the columns each query filters and joins on. An index belongs to one table: `active` and `ticker` live in different tables, so no single index covers both.

{% hint style="warning" %}

**The `mongodb` profile must keep working.** HexaStock also runs with MongoDB. If your team skips the optional MongoDB adapters (O3), switch the whole watchlist feature off under that profile: no watchlist beans, no scheduler, no routes (a signed-in user gets 404). The application must still start, and every existing test must still pass. One simple way is to register the watchlist beans only under the `jpa` profile.

{% endhint %}

## Adapter contract tests

> **Required** · R6

Follow the portfolio pattern: an abstract contract test (like `AbstractPortfolioPortContractTest`) and one subclass per database (like `JpaPortfolioRepositoryContractTest`). They use Testcontainers, so run `./mvnw clean verify` with Docker running.

If you use the project’s JPA contract pattern, repeat the `@Test` overrides and delegate to `super` as in `JpaPortfolioRepositoryContractTest`. In that setup, an inherited method can run without the test transaction required by `flush()`. Verify transaction boundaries in your own setup. For concurrent edits use independent committed transactions and clean up their rows.

| Check | Evidence |
|---|---|
| Round trip | ID, names, active flag and every alert survive save and reload, also after an edit |
| Duplicates | A stored list never holds the same ticker and threshold twice, even after two concurrent edits |
| Active filter | Inactive watchlists are left out of both queries |
| Distinct tickers | A ticker used in two lists comes back once |
| Threshold boundary | At 145, only 150 fires among 150, 140 and 130; equality fires |
| Row identity | Two alerts stay apart even when owner and list names coincide |
| Precision | Domain and database agree on two decimals |

Finally, check that every new `watchlist` package is in rule 12 and in `ArchitectureCoverageTest`, and keep `./mvnw test -Dgroups=architecture` green.

![Proposed command and detection paths](../../../.gitbook/assets/cqrs-read-vs-write-overview.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/cqrs-read-vs-write-overview.svg)

To finish the required work, continue with [the design review (R7)](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md) and [the hand-in checklist (R8)](TEAM-PLAN-AND-HAND-IN.md#what-to-hand-in). The remaining sections are optional.

## MongoDB adapters

> **Optional** · O3

Write the repository adapter and the query adapter for MongoDB in `persistence/mongodb`. They must pass the **same** contract tests: add one MongoDB subclass for each abstract test. One document per watchlist with its alerts inside is a natural shape; the queries then filter inside the alert list. Propose indexes for the two queries and justify whether one index can serve both. Once this works, the feature runs under the `mongodb` profile too.

## Measure the queries

> **Optional** · O4

Load realistic data, for example 10,000 watchlists and 50,000 alerts spread over 200 tickers. Run `EXPLAIN` and `EXPLAIN ANALYZE` on both read queries, before and after your indexes. In the README, report for each query the plan (which index, which join order, how many rows were examined), the time, and what your index changed.

**Checkpoint:** in your data, which of the two queries runs more often in one cycle, and which index helps it?

[Previous: detect and notify](02-DETECTION-AND-PORTS.md) · Next: [optional alert extensions](04-PROGRESSIVE-EXTENSIONS.md).
