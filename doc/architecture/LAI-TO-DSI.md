# From IAL to ISD: same features, a new shape inside

Think back to the ticketing application you built in Internet Applications Laboratory (IAL in English, LAI in Catalan). Which layer handled an HTTP request? Where did you put the business rules? Find those two responsibilities in HexaStock first.

This term in Information Systems Design (ISD in English, DSI in Catalan and Spanish), you will use HexaStock to explore a different way to connect those parts.

If you are reading independently and have never seen the IAL project, you can start with [Alice’s sale](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md).

## The two projects are different apps

| | IAL project | ISD project (HexaStock) |
|---|---|---|
| Business | Ticket sales (events, venues, holds, orders) | A personal stock portfolio |
| First package level | Features | Features |
| Inside each feature | **Layers** | **Hexagon** (ports and adapters) |
| Platform | Java 25, Spring Boot 4.1, Maven | Java 25, Spring Boot 4.2, Maven |

HexaStock also has a layered teaching version that uses the IAL structure. In both versions, the portfolio and its holdings enforce the same trading rules. What changes is how the application saves the result.

## The picture

![IAL: the service imports the repository. ISD: the adapter implements a port the core owns](../../.gitbook/assets/lai-to-dsi.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/lai-to-dsi.svg)

## Where each IAL layer went

| IAL layer | In HexaStock | Example in `portfolio` |
|---|---|---|
| `web` | `adapter/in/web` | `PortfolioRestController`, `SaleRequestDTO` |
| `application` | `application/port/in` (interfaces) + `application/service` (classes) | `PortfolioStockOperationsUseCase` + `PortfolioStockOperationsService` |
| `domain` | `domain` | `Portfolio`, `Holding`, `Lot` |
| `persistence` | `application/port/out` (interface owned by the core) + `adapter/out/persistence` (implementation) | `PortfolioPort` + `JpaPortfolioRepository` |
| `configuration` | `bootstrap` | `SpringAppConfig`, `SecurityConfig` |
| `shared` | `shared` | `Money`, `Ticker`, `UserId` |

**First check.** Alice tries to sell 16 shares when she owns 15. The web controller receives the request. Which part rejects the sale even in a Java test that never starts the web application?

<details>

<summary>Check your answer</summary>

The rule lives in `portfolio.domain`. `Portfolio.sell` asks `Holding.sell` to sell the shares, and the holding checks how many are available.

</details>

You can now [follow the sale in Stage 1](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md). Come back to the comparison below after [Stage 6](../tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md), when you have seen how the application saves a portfolio.

## The one big change: the persistence arrow turns around

In the IAL style, the application service imports the repository from the persistence layer. In layered HexaStock, `PortfolioStockOperationsService` uses a Spring Data repository to load the portfolio. The domain objects have JPA mappings, but `Holding.sell` needs no repository to decide which lots to consume.

{% hint style="info" %}

On `main`, the application defines the interface it needs, `PortfolioPort`. The service uses that interface and the JPA and MongoDB adapters implement it. The persistence code now depends on a contract owned by the application. This is **dependency inversion**.

{% endhint %}

### What you can check in HexaStock

* Both versions test `PortfolioStockOperationsService` without a database. The layered test substitutes the Spring Data repositories. On `main` the test substitutes the application’s ports.
* A Spring profile selects the MySQL or MongoDB adapter at startup. The service stays the same. You still need the selected database running, and switching profiles does not copy your data.
* Both branches run `PortfolioTest` without a database. On `main` we also keep the domain free of JPA annotations. That choice adds a mapper between domain objects and JPA entities.

## Two smaller changes

1. **Use cases are interfaces.** The controller depends on `PortfolioStockOperationsUseCase`, not on the service class (ArchUnit [rule 5](ARCHITECTURE-MAP.md)).
2. **Features talk through a contract.** `portfolio` gets prices from `marketdata` only through use cases such as `GetStockPriceUseCase` ([rule 9](ARCHITECTURE-MAP.md)). In IAL you may have called another feature's service directly.

## Try it

1. Open `PortfolioStockOperationsService`. Which of its constructor parameters are interfaces owned by the core?
2. Find the class that implements `PortfolioPort` for MySQL. In which folder is it?
3. Run `./mvnw test -Dgroups=fast`. No database starts. Which tests let the service run without one?

<details>

<summary>Check your answers</summary>

1. All three: `PortfolioPort`, `TransactionPort` and `GetStockPriceUseCase` from `marketdata`.
2. `JpaPortfolioRepository`, in `portfolio/adapter/out/persistence/jpa/repository`.
3. `PortfolioStockOperationsServiceTest`, with Mockito mocks of those three ports.

</details>

More: [architecture map](ARCHITECTURE-MAP.md) · [dependency inversion in the sale](../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md) · [ADR-017](adr/ADR-017-feature-first-packages-in-one-maven-module.md).

Continue with [Stage 1](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) on your first visit, or [Stage 7](../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) if you came back after studying persistence.
