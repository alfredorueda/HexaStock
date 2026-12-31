# Wiring and Testing Inverted Dependencies

**Goal:** connect an interface to an implementation, then explain what can be tested without infrastructure.

**Prerequisite:** [dependency inversion through a sale](../DEPENDENCY-INVERSION-STOCK-SELLING.md).

## Constructor injection makes the choice explicit

The service constructor receives three interfaces in this order:

```java
public PortfolioStockOperationsService(
        PortfolioPort portfolioPort,
        GetStockPriceUseCase getStockPriceUseCase,
        TransactionPort transactionPort)
```

This signature is an excerpt, not a complete class. The full implementation is in [PortfolioStockOperationsService.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java).

`PortfolioPort` and `TransactionPort` are portfolio's outbound ports. `GetStockPriceUseCase` is market data's public contract.

![The same three interfaces get real adapters chosen by Spring profiles when the application runs, and Mockito doubles in PortfolioStockOperationsServiceTest](../../../.gitbook/assets/di-plugs-runtime-vs-test.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/dependencyInversion/diagrams/Rendered/di-plugs-runtime-vs-test.svg)

`SpringAppConfig`, in the `bootstrap` package, creates the services with `@Bean` methods. It builds `GetStockPriceService` from the selected `StockPriceProviderPort` adapter and passes that use case to the sale service. Profiles select the concrete adapters. Choose one persistence profile and one price profile:

| Profile | Quote implementation |
|---|---|
| `finhub` | `FinhubStockPriceAdapter` calls Finnhub. |
| `alphaVantage` | `AlphaVantageStockPriceAdapter` calls Alpha Vantage. |
| `mockfinhub` | `MockFinhubStockPriceAdapter` generates random prices. |
| `demomarket` | `DemoMarketStockPriceAdapter` invents prices that move smoothly and have a past. |

Only `DemoMarketStockPriceAdapter` also implements the second provider port, `ClosingPriceProviderPort`, which gives the price of each past day. With the other profiles, `NoClosingPricesAdapter` takes its place, and a request for [closing prices](../../api/US-12-GET-CLOSING-PRICES.md) answers 501.

The repository's spelling is `finhub` for the profile and Java class, while the provider's name is Finnhub. The random and invented prices are useful for a demonstration, but fixed expected calculations need a controlled quote.

For a local application without credentials, follow the [README setup](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) and run, from the repository root:

```bash
docker compose up -d --wait mysql
./mvnw spring-boot:run "-Dspring-boot.run.profiles=jpa,mockfinhub"
```

The first command waits until MySQL is ready. When the application is running, [sign in](../../frontend/02-SIGNING-IN.md) before you send requests; [calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http) does it for you. Changing only the quote profile changes provider selection; it does not make provider latency, quote freshness or failures identical.

## Test the orchestration through the ports

In a service unit test, provide a portfolio containing known lots, a `GetStockPriceUseCase` test double returning a fixed `StockPrice`, and a transaction port that captures the recorded sale. Instantiate the service directly. `PortfolioStockOperationsServiceTest` builds the service this way, with Mockito doubles for the three interfaces. It is a fast test (no Docker):

```bash
./mvnw test -Dtest=PortfolioStockOperationsServiceTest
```

Verify the result and recorded data. A call-count assertion alone does not show that the correct amount, ticker or quantity was saved. Keep the detailed FIFO arithmetic in domain tests; use the service test to check coordination and relevant failure paths.

This test needs no database or external API. It also cannot prove database rollback, locking, Spring profile selection or HTTP error mapping. Those concerns need integration tests. See [Stage 9](../sellStocks/SELL-STOCK-09-VERIFICATION.md) for the complementary levels.

## Extend the adapter without overstating the guarantee

A new provider may fit the existing port if it can satisfy the same semantic contract. Put it in `marketdata/adapter/out/provider` and implement `StockPriceProviderPort`. Add its configuration and adapter tests, and verify that the expected profile selects it. The sale still calls `GetStockPriceUseCase`. A provider that also supports price history needs the separate `ClosingPriceProviderPort`.

If the new requirement introduces quote currencies, exchange timestamps or freshness constraints not represented by the port, the contract may need to evolve too. An interface reduces coupling to protocol details; it does not eliminate the need to coordinate semantic changes.

The current external adapters use Spring caching with a configured five-minute expiry and a maximum of 1,000 entries. The two demonstration adapters have no cache. A cached quote may be reused rather than fetched again.

Decorators for fallback, additional caching or audit metadata are possible extensions. They are not automatically configured by declaring another implementation of the same port: wiring must distinguish the delegate from the wrapper. Recording a provider name in a log also does not, by itself, satisfy a complete audit requirement.

## Checkpoint

A service unit test passes with a fixed-price provider. What remains unverified?

<details>

<summary>Check your answer</summary>

External response parsing, runtime wiring, database transaction behavior and the HTTP response. Use separate adapter and integration tests for those boundaries.

</details>

[Back to dependency inversion](../DEPENDENCY-INVERSION-STOCK-SELLING.md) · [Continue to consistency](../CONCURRENCY-PESSIMISTIC-LOCKING.md)
