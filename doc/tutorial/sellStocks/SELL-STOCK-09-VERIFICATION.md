# 9. Verify the complete flow

**Goal:** Connect deterministic HTTP tests to the specification.

**Time:** 15–20 min.

## Choose the test that answers the question

| Layer | Existing test | Evidence provided |
| --- | --- | --- |
| Lot algorithm | `HoldingTest` | FIFO cost and remaining lots |
| Aggregate | `PortfolioTest` | Cash and inventory change together in memory |
| Application | `PortfolioStockOperationsServiceTest` | Orchestration through port doubles |
| REST adapter | `PortfolioRestControllerTest` | HTTP mapping with mocked use cases |
| Persistence | `JpaPortfolioRepositoryContractTest`, `MongoPortfolioRepositoryContractTest` | Port behaviour against real storage |
| Full request | `PortfolioTradingRestIntegrationTest` | HTTP, wiring, domain and MySQL round trips |
| Architecture | `HexagonalArchitectureTest`, `FeatureBoundariesTest`, `ArchitectureCoverageTest` | Dependency rules inside and between features |

Each test is evidence for its own assertions, not proof of every input, failure or concurrency schedule.

## Make the price sequence deterministic

The [trading integration test](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioTradingRestIntegrationTest.java) imports a `@TestConfiguration` with a `@Primary` price adapter. Its constructor needs a fallback price:

```java
@Bean
@Primary
FixedPriceStockPriceAdapter fixedPriceStockPriceAdapter() {
    return new FixedPriceStockPriceAdapter(Price.of("150.00"));
}
```

Each fetch takes the next queued price, or 150.00 when the queue is empty. This makes the trading tests deterministic; other integration classes may use the random `mockfinhub` adapter.

Before **each** Gherkin scenario, the fixture clears the queue, creates Alice's portfolio, deposits 100000, then queues and consumes **100.00** for the 10-share purchase and **120.00** for the 5-share purchase. The test queues **150.00** for its sale. The deposit differs from the domain example, but the sale result and cash increase are the same.

The test swaps the adapter behind `marketdata`'s `StockPriceProviderPort`; the domain and the use cases do not change.

## Assert exact financial results

This excerpt from `GherkinFifoScenarios` uses that fixture and its helper methods:

```java
@Test
@SpecificationRef(value = "US-07.FIFO-2", level = TestLevel.INTEGRATION,
                  feature = "sell-stocks.feature")
void sellSharesAcrossMultipleLots_FIFOGherkinScenario() {
    fixedPriceAdapter.enqueuePrice(Price.of("150.00"));

    sellPrecise(portfolioId, "AAPL", 12)
            .statusCode(200)
            .body("proceeds", comparesEqualTo(new BigDecimal("1800.00")))
            .body("costBasis", comparesEqualTo(new BigDecimal("1240.00")))
            .body("profit", comparesEqualTo(new BigDecimal("560.00")));

    getHoldings(portfolioId)
            .body("find { it.ticker == 'AAPL' }.remaining", equalTo(3));
}
```

`sellPrecise(...)` sets REST Assured's JSON number type to `BIG_DECIMAL`, and `comparesEqualTo(...)` compares values whatever their decimal scale, so no financial field is checked as a binary floating-point number.

For these lots, FIFO cost is **1240.00**; LIFO cost would be **1300.00** (`5 × 120 + 7 × 100`), so this cost basis tells the two policies apart. The HTTP test checks the remaining shares; the domain test also checks the surviving lot.

## Run checks in increasing scope

From the repository root:

```bash
# Architecture rules only (a few seconds)
./mvnw test -Dgroups=architecture

# Fast tests: domain, application services, architecture and more; no Docker, no Spring Boot application
./mvnw test -Dgroups=fast

# REST adapter slice test with mocked use cases; no database
./mvnw test -Dtest=PortfolioRestControllerTest
```

For the full build (all tests), start Docker first:

```bash
./mvnw clean verify
```

Testcontainers starts MySQL and MongoDB in Docker. The trading HTTP tests use MySQL, the `test`, `jpa` and `mockfinhub` profiles and the fixed price adapter, so no market API key is needed.

## Close the traceability chain

```text
US-07 acceptance criteria
  → sell-stocks.feature / US-07.FIFO-2
  → @SpecificationRef on a JUnit method
  → assertions against production behaviour
```

`@SpecificationRef` ([Stage 1](SELL-STOCK-01-BEHAVIOUR.md)) is only a label: it runs nothing, so check that the assertions really match the scenario.

The three architecture test classes in the first table run the rules listed in section 4 of the [architecture map](../../architecture/ARCHITECTURE-MAP.md). The [boundaries lesson](../../learning/LESSON-GUARD-THE-BOUNDARIES.md) shows one of them failing.

You can now follow a sale from HTTP request to committed response. For deeper study, use the [references](SELL-STOCK-REFERENCE.md) or choose an [exercise](SELL-STOCK-EXERCISES.md).

## Checkpoint

What would a passing 1240.00 cost-basis assertion miss if it were the only assertion? Name one domain check and one infrastructure check needed to complement it.

**Check your answer:** It could miss an incorrect cash update or incorrectly retained lots. Assert cash and surviving lot state through the aggregate; use persistence/HTTP tests for save-and-reload behaviour and dedicated transactional/concurrency tests for rollback and competing writes.

---

[Previous](SELL-STOCK-08-ERRORS.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Optional exercises](SELL-STOCK-EXERCISES.md) · [Next: Architecture map](../../architecture/ARCHITECTURE-MAP.md)
