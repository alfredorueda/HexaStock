# 4. Cross the HTTP boundary

**Goal:** Map a request onto the ports and feature packages.

**Study time:** 10–15 minutes, including the checkpoint. **Before starting:** complete [Stage 3](SELL-STOCK-03-FIFO.md).

## The original hexagonal view

This original overview places the application core inside the hexagon, with the REST adapter on the left and persistence and market adapters on the right. Ports sit on the boundary; the application service coordinates the domain model within it.

![Original HexaStock hexagonal architecture: application core, inbound and outbound ports, domain model and external adapters](../../../.gitbook/assets/hexastock-hexagonal-code-dependencies.png)

[Open the original diagram at full size](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/HexaStock_Hexagonal_Diagram_Code_Dependencies.png)

*Original diagram developed with the collaboration of Víctor García. Use the full-size link to inspect the smaller labels.*

The image retains its original labels and shows the JPA/MySQL configuration. Compare it with the current code:

* The persistence adapters are named `JpaPortfolioRepository` and `JpaTransactionRepository`, and the Finnhub implementation is `FinhubStockPriceAdapter`.
* In the image, the service uses `StockPriceProviderPort`. Today, prices belong to the `marketdata` feature, and the service asks for them through `GetStockPriceUseCase` ([Stage 5](SELL-STOCK-05-ORCHESTRATION.md)).
* The package map below also includes the alternative MongoDB adapter.

## Map the packages to responsibilities

The domain behaviour already works without HTTP. Hexagonal Architecture connects it to the outside world through ports owned by the application core.

All code is one Maven module. Under `cat.gencat.agaur.hexastock`, the packages are organised by feature first, with a hexagon inside each feature:

| Package | Responsibility in the sale |
| --- | --- |
| `portfolio.domain` | `Portfolio`, `Holding`, `Lot` and `SellResult`: business rules in plain Java |
| `shared.domain` | `Money`, `Price`, `ShareQuantity` and `Ticker`: shared values any feature can use |
| `portfolio.application` | The use case (`port.in`), the service, and the ports it needs (`port.out`) |
| `portfolio.adapter.in.web` | Controller, DTOs and HTTP error mapping for portfolio errors |
| `portfolio.adapter.out.persistence.jpa` | JPA mapping and MySQL persistence |
| `portfolio.adapter.out.persistence.mongodb` | MongoDB mapping and persistence |
| `marketdata` | Stock prices: `GetStockPriceUseCase` and the providers in `adapter.out.provider` |
| `bootstrap` | Wiring (`SpringAppConfig`) and the retry aspect |

The [architecture map](../../architecture/ARCHITECTURE-MAP.md) shows the full package tree.

The dependency direction and runtime call direction are different. The service calls a persistence adapter at runtime, but the adapter's source code depends on the application's port interface.

Because everything is one module, a wrong import still compiles. ArchUnit rules fail the build when the tests run (`./mvnw test -Dgroups=architecture` runs only them). The twelve rules are listed in the [architecture map](../../architecture/ARCHITECTURE-MAP.md); [Stage 9](SELL-STOCK-09-VERIFICATION.md) returns to them.

![Dependency map: REST and persistence adapters depend on the portfolio application; the application depends on the domain and on market data's GetStockPriceUseCase; bootstrap wires them](../../../.gitbook/assets/sell-architecture-overview.png)

[Open the scalable diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-architecture-overview.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-architecture-overview.puml)

## Translate one request

Endpoint: **`POST /api/portfolios/{id}/sales`**. Assume the portfolio already contains our two example lots and the selected price provider supplies 150.00. The client supplies the ticker and quantity, **not the execution price**.

```json
{
  "ticker": "AAPL",
  "quantity": 12
}
```

The sell endpoint in [PortfolioRestController.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/cat/gencat/agaur/hexastock/portfolio/adapter/in/web/PortfolioRestController.java):

```java
@PostMapping("/{id}/sales")
public ResponseEntity<SaleResponseDTO> sellStock(@PathVariable String id,
                                                @RequestBody SaleRequestDTO request) {
    SellResult result = portfolioStockOperationsUseCase.sellStock(
            PortfolioId.of(id),
            Ticker.of(request.ticker()),
            ShareQuantity.positive(request.quantity()));
    return ResponseEntity.ok(
            new SaleResponseDTO(id, request.ticker(), request.quantity(), result));
}
```

The controller depends on `PortfolioStockOperationsUseCase`, the **inbound port**. Spring injects its implementation. The interface and implementation are not two independent network hops.

![REST controller validates value objects, calls the inbound port and maps SellResult to a 200 response](../../../.gitbook/assets/sell-http-to-port.png)

[Open the scalable diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-http-to-port.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-http-to-port.puml)

## Translate the result back

`SaleResponseDTO` extracts `BigDecimal` amounts from `Money`. For this example, HTTP status is **200 OK** and the JSON body is:

```json
{
  "portfolioId": "example-portfolio-id",
  "ticker": "AAPL",
  "quantity": 12,
  "proceeds": 1800.00,
  "costBasis": 1240.00,
  "profit": 560.00
}
```

`example-portfolio-id` is a placeholder for the actual created portfolio ID. The exact numeric result requires the stated purchase history and controlled provider price; calling a live provider cannot guarantee it.

**Source to inspect:** [SaleResponseDTO.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/cat/gencat/agaur/hexastock/portfolio/adapter/in/web/SaleResponseDTO.java).

## Checkpoint

A client sends quantity `0`. Does the service load a portfolio? Where is the quantity rejected, and why does the domain retain its own check?

**Check your answer:** `ShareQuantity.positive(...)` throws before the inbound-port call, so the service does not load anything. The aggregate retains its check because another adapter or a Java caller could pass `ShareQuantity.ZERO`.

**Stop here** when you can explain the answer without looking at the code. You can resume at the next stage later.

---

[Previous](SELL-STOCK-03-FIFO.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 5](SELL-STOCK-05-ORCHESTRATION.md)
