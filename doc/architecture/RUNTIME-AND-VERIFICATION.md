# Runtime and verification: separate the guarantees

**Prerequisite:** [the architecture map](ARCHITECTURE-MAP.md). **Outcome:** distinguish persistence mapping, transaction atomicity, concurrency control and automated evidence.

## Configuration baseline

| Concern | Repository configuration |
|---|---|
| Runtime | Java 25; Spring Boot 4.2.1 (Spring Framework 7.1). See [ADR-018](adr/ADR-018-java-25-and-spring-boot-4.md) |
| Packaging | One Maven module, executable JAR; run locally with `spring-boot:run` |
| Persistence selection | Choose `jpa` or `mongodb` |
| Quote selection | Choose `finhub`, `alphaVantage`, `mockfinhub` or `demomarket` |
| Signing in | Access token: 10 minutes. Session: 7 days. `HEXASTOCK_SIGNING_KEY` is optional: without it, each run makes its own key |
| Local HTTP port | 8081 |
| MySQL | Compose and Testcontainers image 8.4.13 (8.4 LTS), host port 3307 |
| MongoDB | Replica-set configuration for multi-document transactions; connection property `spring.mongodb.uri` |
| Quote cache | Caffeine, 1,000 entries, expiration 300 seconds after insertion |
| Test infrastructure | JUnit 6 (Jupiter API), REST Assured 6.3.0, Testcontainers 2.0.5, WireMock 3.13.3 and ArchUnit 1.5.1 |

These are pinned project choices, not claims about the newest available versions. The `finhub` profile and class spelling has one `n`; the provider is named Finnhub. The random mock avoids a real API key but does not provide a repeatable price. `demomarket` needs no key either: its price depends only on the ticker and the moment, and it is the only provider with past prices. Tests requiring exact prices use a fixed provider.

The default JPA configuration uses `create-drop`. Treat that local database as disposable: the configuration does not preserve application data across normal schema creation/teardown. A runnable JAR does not, by itself, establish a production deployment strategy.

## Mapping is not transaction management

Domain objects have no JPA annotations. `PortfolioMapper`, `HoldingMapper`, `LotMapper` and `TransactionMapper` translate with `toJpaEntity()` and `toModelEntity()`. `UserMapper` and `SessionMapper` do the same in `identity`. MongoDB has its own document mappings.

JPA cascades propagate persistence operations through the portfolio's holdings and lots; orphan removal deletes children removed from the entity graph. Collections are lazy and use `@BatchSize(30)`. In a simple cold load of one portfolio with H holdings, `2 + ceil(H / 30)` is a useful estimate, not an invariant query count. Actual queries depend on the persistence context, data and fetch plan. Joining a nested chain is not automatically a Cartesian product; fetching sibling collections can multiply rows.

The application transaction coordinates portfolio changes and the separate transaction record. Cascading a portfolio graph does not save that independent history record automatically. See [save and reload](../tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md).

When a use case fails, its transaction normally rolls back. `SessionService` needs the opposite in one case: if an old refresh token comes back, it deletes the session **and** rejects the request. `dontRollbackOn = SessionEndedException.class` keeps that deletion.

## Two concurrency mechanisms

| JPA | MongoDB |
|---|---|
| Single-portfolio lookup uses a pessimistic locking query | Document updates use a version check and transaction conflict detection |
| Cooperating access serializes on the portfolio row | A competing update can invalidate an attempt |
| Lock waits, deadlocks and timeouts remain possible | Failed attempts may need bounded retry |

JPA's single-portfolio lookup is also used by reading/reporting services; there is no distinct unlocked adapter lookup. MongoDB uses a transaction-scoped version map for loaded portfolios, with a current-version fallback when no original version is recorded. That fallback is not a universal stale-object check. Sessions in `identity` are protected in the same way: a locking query with JPA, conflict detection and a retry with MongoDB.

![The retry aspect wraps the transactional use case: load, quote, decide, save; a write conflict rolls back and tries again](../../.gitbook/assets/arch-retry-around-transaction.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-retry-around-transaction.svg)

The retry aspect in `bootstrap` recognizes concurrency errors from either adapter. It uses Spring Framework's built-in retry support (`org.springframework.core.retry`), not the Spring Retry library. Its normal service-entry ordering puts retry outside the transaction, allowing a fresh transaction per attempt. Three attempts are the default, not three retries after the first. A repeated attempt may get a different quote or reject the operation after re-reading state. Retry does not make repeated HTTP requests idempotent.

Read [the concurrency lessons](../tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md) before changing this behavior.

## Quote freshness and failures

The Finnhub and Alpha Vantage adapters cache by ticker; the two demonstration adapters do not. Buy, sell, `GET /api/stocks/{symbol}` and the holdings report all use the selected adapter, and so its cache. A cache entry may be reused for five minutes after insertion, and its underlying quote may already be older. This is a teaching trade-off, not an execution-price guarantee.

Four handlers map the known exceptions to Problem Detail responses: `PortfolioExceptionHandler`, `MarketDataExceptionHandler`, `IdentityExceptionHandler` and `SharedExceptionHandler`. Each lives in the `adapter.in.web` package of its feature or of `shared`. `SecurityProblems`, in `bootstrap`, answers a request to a protected endpoint without a valid token with a 401 of the same shape, before any controller runs. Do not infer that every malformed request or unexpected framework exception has the same shape. [The error reference](../api/ERRORS.md) lists the exact mappings and validation order.

## Verification and its limits

{% hint style="info" %}

Run the fast tests first with `./mvnw test -Dgroups=fast`. They need no Docker. The complete `./mvnw clean verify` requires Docker for database-backed tests.

{% endhint %}

![Three nested test commands: clean verify runs the standard Maven suite, -Dgroups=fast runs tagged tests without Docker, -Dgroups=architecture runs only ArchUnit](../../.gitbook/assets/arch-test-commands.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-test-commands.svg)

The project's Surefire configuration selects `*Test` and `*Tests`, including `*IntegrationTest`. There is no Failsafe step. The two tag filters shown above select subsets of that suite. You can also run a single class, for example `./mvnw test -Dtest=PortfolioRestControllerTest`, without running the full build.

The [lab checks](../labs/LABS.md#public-checks) end in `Checks`. Run them separately. A green `clean verify` on the starter tells you the existing application passes its suite, even before you implement a lab.

Shared port contracts check selected persistence behaviors for both adapters. HTTP tests exercise controller-to-database paths. ArchUnit checks structure. All code is in one module, so a dependency on a public type can compile even if a rule forbids it; the ArchUnit rules make the build fail when the tests run (see [the architecture map](ARCHITECTURE-MAP.md)). None substitutes for a concurrent test when the claim is that a second writer waits or a stale version is rejected.

<details>

<summary>Reports, CI artifacts and SonarCloud</summary>

`./mvnw verify` writes the JaCoCo report to `target/site/jacoco/`. CI uploads that folder and `target/surefire-reports/`. The checked-in workflow has no Sonar scanner step; SonarCloud uses its automatic analysis, which does not import coverage. See [CI configuration](../../CI_SETUP.md) before interpreting uploaded artifacts or badges. Protection settings are hosted on GitHub and can change independently of repository files.

</details>

## Checkpoint

A sale is rolled back after a write conflict. Which objects must be reloaded on retry? Which external lookup can change? Which test would establish rollback of both portfolio and transaction record?

<details>

<summary>Check your answer</summary>

* **Reload:** the portfolio, including cash, holdings and lots. Start a new transaction and discard the failed attempt’s aggregate. The request arguments remain the same and a cached quote may still be available.
* **Can change:** the quote. The retry asks `GetStockPriceUseCase` again, so the price may differ.
* **Test:** `SaleRollbackContract` runs in `RetryOnWriteConflictJpaIntegrationTest` and `RetryOnWriteConflictMongoIntegrationTest`. A spy calls the real history adapter, then throws before commit. Independent calls reload cash, shares, lots and transaction history. The concurrent deposit tests in the same classes answer a different question about attempts and final balances.

</details>

**Source evidence:** [configuration](https://github.com/alfredorueda/HexaStock/tree/main/src/main/resources), [JPA adapter](https://github.com/alfredorueda/HexaStock/tree/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa), [MongoDB adapter](https://github.com/alfredorueda/HexaStock/tree/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/mongodb), [retry aspect](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java), [pom.xml](https://github.com/alfredorueda/HexaStock/blob/main/pom.xml).

Next, [try breaking an architecture rule](../learning/LESSON-GUARD-THE-BOUNDARIES.md). You can also return to [the technical reference](TECHNICAL-ARCHITECTURE-SPECIFICATION.md) or explore the [decision records](adr/README.md).
