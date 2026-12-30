# ADR-013: Cache stock prices with Caffeine

## Status

Accepted

## Context

A buy or sale requests a quote after the ownership check. A performance report requests one quote per distinct ticker in the holdings. A portfolio with no holdings needs none. Repeated lookups for the same ticker can consume Finnhub or Alpha Vantage quota and add latency.

## Decision

Cache stock price responses using Spring Cache backed by Caffeine. Configuration:

- **Cache name:** `stockPrices`
- **Time-to-live:** 5 minutes (`expireAfterWrite=5m`)
- **Maximum entries:** 1,000
- **Cache annotation:** The Finnhub and Alpha Vantage adapters use `@Cacheable(cacheNames = "stockPrices", key = "#ticker.value()", sync = true)`. The demo adapters run without this cache.
- **Placement:** Adapter annotations use Spring Cache; `SpringAppConfig` in the `bootstrap` package enables caching, and `application.properties` supplies the settings

## Alternatives considered

- **Redis:** Distributed cache suitable for multi-instance deployments. Adds infrastructure complexity for a single-instance educational project. Standard alternative.
- **No caching:** Repeated lookups against an external provider would consume more quota. Rejected.
- **EhCache:** Another popular Java cache. This repository does not benchmark it against Caffeine. Standard alternative.
- **Provider batch quotes:** The paid plans of some providers return many tickers in one request (Alpha Vantage's realtime bulk quotes, for example). This complements the cache: a production deployment on such a plan could send the tickers missing from the cache in one request. Deferred: the course uses the free plans, which quote one ticker per request.
- **Longer TTL:** Would reduce API calls further but increase the staleness of price data. 5 minutes is a balance between freshness and API quota preservation for a non-HFT use case.

## Consequences

**Positive:**
- Can reduce external API calls for repeated lookups of the same ticker.
- Caffeine supplies an in-process cache; this decision does not establish an end-to-end performance bound.
- Spring `@Cacheable` provides transparent caching without modifying service logic.
- The five-minute policy deliberately allows reuse; it does not guarantee a fresh market quote.

**Negative:**
- Entries may be reused for up to five minutes after insertion; the provider quote may already be older.
- Cache is local to the JVM instance (no sharing across instances).
- Cache eviction policy (size-based + time-based) may evict actively traded tickers.
- Only calls that enter through the Spring proxy are cached. A call from inside the adapter to its own cached method skips the cache.

## Repository evidence

- Root `pom.xml`: `spring-boot-starter-cache`, `com.github.ben-manes.caffeine:caffeine`
- `application.properties`: `spring.cache.type=caffeine`, `spring.cache.cache-names=stockPrices`, `spring.cache.caffeine.spec=expireAfterWrite=5m,maximumSize=1000`
- `SpringAppConfig.java`: `@EnableCaching`
- `FinhubStockPriceAdapter.java` and `AlphaVantageStockPriceAdapter.java` (package `marketdata.adapter.out.provider`): `@Cacheable(cacheNames = "stockPrices", key = "#ticker.value()", sync = true)`. The two demonstration adapters (`mockfinhub` and `demomarket`) are not cached.
- `GetStockPriceService.getPrices` calls the provider port once per ticker, so each lookup of the holdings report goes through the cache proxy. Until issue #50 a default method on the port called the adapter from the inside and the report skipped the cache.
- `StockPriceCacheTest`: the Finnhub adapter behind Spring's cache, against WireMock; single and set-based lookups reach the provider once per ticker.
- `README.md`: provider profile setup

## Relation to other specifications

- **Gherkin:** Caching is transparent to behavioral specifications. A repeated request can receive a cached quote; tests must control the provider and cache state when asserting exact prices.
- **OpenAPI:** The `GET /api/stocks/{symbol}` endpoint returns stock prices. Caching affects latency and freshness and must be considered when interpreting the returned price and timestamp.
- **PlantUML:** Not directly represented. Could be visualized in a deployment or component diagram showing the cache layer.
