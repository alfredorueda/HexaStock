# Dependency Inversion Through a Stock Sale

**Goal:** explain why the sale service can use different quote providers without importing their implementations.

**Prerequisites:** Java interfaces and the [project overview](sellStocks/HEXASTOCK-PROJECT-OVERVIEW.md). Study this topic in two sessions:

1. Read this page and identify the source-code dependencies.
2. Continue with [wiring, tests and extension limits](dependencyInversion/WIRING-AND-TESTING.md).

## Start with the capability the service needs

A sale needs a stock price. The core should express that need without describing a provider's HTTP URL or JSON fields. Prices belong to the `marketdata` feature, so the sale goes through two interfaces:

| Interface | Package | Operation |
|---|---|---|
| `GetStockPriceUseCase` | `marketdata.application.port.in` | `StockPrice getPrice(Ticker ticker)` |
| `StockPriceProviderPort` | `marketdata.application.port.out` | `StockPrice fetchStockPrice(Ticker ticker)` |

`GetStockPriceUseCase` is market data's public contract: the portfolio feature may use it. `StockPriceProviderPort` is market data's own outbound port: it says what market data needs from a quote provider.

`Ticker` is in `shared.domain` and `StockPrice` is in `marketdata.domain`. `GetStockPriceUseCase` also has `getPrices(Set<Ticker>)`. `GetStockPriceService` answers it by calling `fetchStockPrice` once per ticker: there is no provider-side batch request, and every lookup can use the quote cache.

## Follow the two directions

The source-code dependencies are:

```text
PortfolioStockOperationsService → GetStockPriceUseCase   ← GetStockPriceService
GetStockPriceService            → StockPriceProviderPort ← FinhubStockPriceAdapter
```

![Left: source-code imports point at interfaces, and the Finnhub adapter implements market data's port. Right: at run time the calls flow from the sale service out to the Finnhub API](../../.gitbook/assets/di-two-directions.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/dependencyInversion/diagrams/Rendered/di-two-directions.svg)

Every arrow points at an interface owned by an application layer. No service imports an adapter. Market data owns `StockPriceProviderPort` and the provider adapters implement it. This is the dependency inversion that lets the core describe its needs while external code supplies the implementation.

The portfolio service does not even know `StockPriceProviderPort`. It only sees market data's public contract. Rule 9 in the [architecture map](../architecture/ARCHITECTURE-MAP.md) checks this.

At runtime, the service still calls an adapter object through these interfaces. Source dependency direction and runtime call direction are different concepts.

![Ports and adapters around the sale use case](../../.gitbook/assets/sell-architecture-overview.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-architecture-overview.svg)

For the original hexagonal drawing and its attribution, see [Stage 4](sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md).

## Locate the responsibilities

| Participant | Responsibility in the sale |
|---|---|
| `PortfolioRestController` | Convert HTTP input and invoke an inbound port. |
| `PortfolioStockOperationsUseCase` | Describe the application operation available to callers. |
| `PortfolioStockOperationsService` | Load the portfolio, obtain a quote, call the domain and save results. |
| `Portfolio` and `Holding` | Validate the sale and perform FIFO accounting. |
| `GetStockPriceUseCase` | Market data's public contract: give the current price of a ticker. |
| `GetStockPriceService` | Implement that contract by calling the provider port. |
| `StockPriceProviderPort` | Describe the quote capability market data needs from a provider. |
| Price adapters (`marketdata.adapter.out.provider`) | Call a provider or generate a demonstration quote. |
| Persistence adapters (`portfolio.adapter.out.persistence`) | Map and store portfolio state and transaction records. |

The service depends on concrete domain objects as well as port interfaces. Dependency inversion does not mean that every type in a program must be an interface.

The domain production code has no Spring or persistence imports. The application uses Jakarta transaction annotations. Spring Boot supplies the transaction infrastructure, and the `bootstrap` package wires the implementations. A direct Java constructor call in a unit test does not activate transaction interception.

## Checkpoint

Would moving `StockPriceProviderPort` into the Finnhub adapter package (`marketdata.adapter.out.provider`) preserve the same dependency direction?

<details>

<summary>Check your answer</summary>

No. `GetStockPriceService` would then import an interface from an adapter package. Everything is one Maven module, so this still compiles. But ArchUnit rules 3 and 4 fail the build when the tests run: the application layer may not depend on adapters. In this design, the application owns the capability contract and the adapter implements it.

</details>

[Next: wiring, testing and extension limits](dependencyInversion/WIRING-AND-TESTING.md)

## References

- Cockburn, Alistair. "Hexagonal Architecture." 2005. https://alistair.cockburn.us/hexagonal-architecture/
- Evans, Eric. *Domain-Driven Design: Tackling Complexity in the Heart of Software.* Addison-Wesley, 2003.
- Martin, Robert C. "The Dependency Inversion Principle." *C++ Report*, vol. 8, no. 6, 1996, pp. 61–66. (Original statement of DIP.)
- Martin, Robert C. *Clean Architecture: A Craftsman's Guide to Software Structure and Design.* Prentice Hall, 2017. (Chs. 11 and 22.)
- Vernon, Vaughn. *Implementing Domain-Driven Design.* Addison-Wesley, 2013.

