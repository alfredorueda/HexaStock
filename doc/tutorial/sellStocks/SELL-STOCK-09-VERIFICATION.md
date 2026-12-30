---
description: Connect deterministic HTTP tests to the specification.
---

# 9. Verify the complete flow

![Stage 9 of 9](../../../.gitbook/assets/sell-path-9.png)

**Time:** 15–20 min.

## Choose the test that answers the question

![What each test covers, from HoldingTest (domain only) to the full HTTP-to-MySQL test](../../../.gitbook/assets/sell-test-scope.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-test-scope.svg)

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

Run these from the repository root. First, the architecture rules only (a few seconds):

```bash
./mvnw test -Dgroups=architecture
```

The fast tests: domain, application services, architecture and more, with no Docker and no Spring Boot application:

```bash
./mvnw test -Dgroups=fast
```

The REST adapter slice test, with mocked use cases and no database:

```bash
./mvnw test -Dtest=PortfolioRestControllerTest
```

For the standard Maven build, start Docker first. The [lab checks](../../labs/LABS.md#public-checks) run separately.

```bash
./mvnw clean verify
```

Testcontainers starts MySQL and MongoDB in Docker. The trading HTTP tests use MySQL, the `test`, `jpa` and `mockfinhub` profiles and the fixed price adapter, so no market API key is needed.

## Close the traceability chain

```text
US-07 acceptance criteria
  → sell-stocks.feature / US-07.FIFO-2
  → @SpecificationRef on a JUnit method
  → assertions against production behavior
```

{% hint style="warning" %}

**`@SpecificationRef` ([Stage 1](SELL-STOCK-01-BEHAVIOUR.md)) is only a label:** it runs nothing, so check that the assertions really match the scenario.

{% endhint %}

The three architecture test classes at the bottom of the figure run the rules listed in section 4 of the [architecture map](../../architecture/ARCHITECTURE-MAP.md). The [boundaries lesson](../../learning/LESSON-GUARD-THE-BOUNDARIES.md) shows one of them failing.

You can now follow a sale from HTTP request to committed response. You are ready for [Lab 1 · A new price provider](../../labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md): a new adapter behind an existing port. For deeper study, use the [references](SELL-STOCK-REFERENCE.md) or the optional [extra exercises](../../extra-exercises/EXTRA-EXERCISES.md).

## Checkpoint

What would a passing 1240.00 cost-basis assertion miss if it were the only assertion? Name one domain check and one infrastructure check needed to complement it.

<details>

<summary>Check your answer</summary>

It could miss an incorrect cash update or incorrectly retained lots. Assert cash and surviving lot state through the aggregate; use persistence/HTTP tests for save-and-reload behavior and dedicated transactional/concurrency tests for rollback and competing writes.

</details>

---

[Previous](SELL-STOCK-08-ERRORS.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Extra exercises](../../extra-exercises/EXTRA-EXERCISES.md) · [Next: Architecture map](../../architecture/ARCHITECTURE-MAP.md)
