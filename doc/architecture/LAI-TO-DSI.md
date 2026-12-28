# From IAL to ISD: same features, a new shape inside

**Prerequisite:** you built a feature-first, layered Spring Boot app in the Internet Applications Laboratory course (IAL in English, LAI in Catalan). **Outcome:** you can map each IAL layer to HexaStock and explain the one big change.

HexaStock is the project of the course Information Systems Design (ISD in English, DSI in Catalan and Spanish).

## The two projects are different apps

| | IAL project | ISD project (HexaStock) |
|---|---|---|
| Business | Ticket sales (events, venues, holds, orders) | A personal stock portfolio |
| First package level | Features | Features |
| Inside each feature | **Layers** | **Hexagon** (ports and adapters) |
| Platform | Java 25, Spring Boot 4.1, Maven | Java 25, Spring Boot 4.2, Maven |

To compare architectures while keeping the business problem fixed, use the [two versions of the same HexaStock sale](../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md). Both use tactical patterns from Domain-Driven Design (DDD). The portfolio and its holdings enforce the rules in both versions, including when those objects are JPA entities.

## The picture

![IAL: the service imports the repository. ISD: the adapter implements a port the core owns](../../.gitbook/assets/read-lai-to-dsi.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/lai-to-dsi.svg)

## Where each IAL layer went

| IAL layer | In HexaStock | Example in `portfolio` |
|---|---|---|
| `web` | `adapter/in/web` | `PortfolioRestController`, `SaleRequestDTO` |
| `application` | `application/port/in` (interfaces) + `application/service` (classes) | `PortfolioStockOperationsUseCase` + `PortfolioStockOperationsService` |
| `domain` | `domain` | `Portfolio`, `Holding`, `Lot` |
| `persistence` | `application/port/out` (interface owned by the core) + `adapter/out/persistence` (implementation) | `PortfolioPort` + `JpaPortfolioRepository` |
| `configuration` | `bootstrap` | `SpringAppConfig`, `SecurityConfig` |
| `shared` | `shared` | `Money`, `Ticker`, `UserId` |

## The one big change: the persistence arrow turns around

In the IAL style, the application service imports the repository from the persistence layer. In layered HexaStock, `PortfolioStockOperationsService` uses a Spring Data repository to load the portfolio. The domain objects have JPA mappings, but `Holding.sell` needs no repository to decide which lots to consume.

{% hint style="info" %}

On `main`, the application defines the interface it needs, `PortfolioPort`. The service uses that interface and the JPA and MongoDB adapters implement it. The persistence code now depends on a contract owned by the application. This is **dependency inversion**.

{% endhint %}

### What you can check in HexaStock

* Both versions test `PortfolioStockOperationsService` without a database. The layered test substitutes the Spring Data repositories. On `main` the test substitutes the application’s ports.
* You can switch from MySQL to MongoDB with a profile; the service does not change.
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

More: [architecture map](ARCHITECTURE-MAP.md) · [dependency inversion in the sale](../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md) · [ADR-017](adr/ADR-017-feature-first-packages-in-one-maven-module.md) · [layered vs hexagonal](../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md).

After the optional sale comparison, [let the build guard the boundaries](../learning/LESSON-GUARD-THE-BOUNDARIES.md).
