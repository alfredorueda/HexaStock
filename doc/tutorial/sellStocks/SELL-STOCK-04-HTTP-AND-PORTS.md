# 4. Cross the HTTP boundary

**Goal:** Map a request onto the ports and feature packages.

**Time:** 10–15 min.

## The original hexagonal view

Ports sit on the edge of the hexagon. The REST adapter is on the left; persistence and market adapters are on the right.

![Original HexaStock hexagonal architecture: application core, inbound and outbound ports, domain model and external adapters](../../../.gitbook/assets/hexastock-hexagonal-code-dependencies.png)

[Open the original diagram at full size](https://raw.githubusercontent.com/alfredorueda/HexaStock/teaching/lai-to-dsi-layered/doc/tutorial/sellStocks/diagrams/Rendered/HexaStock_Hexagonal_Diagram_Code_Dependencies.png)

*Original diagram developed with the collaboration of Víctor García.*

Some labels are older than the current code:

* The adapters are now `JpaPortfolioRepository`, `JpaTransactionRepository` and `FinhubStockPriceAdapter`.
* The service gets prices through `GetStockPriceUseCase` from `marketdata`, not through `StockPriceProviderPort` ([Stage 5](SELL-STOCK-05-ORCHESTRATION.md)).

## Map the packages to responsibilities

The sale uses these packages under `io.github.alfredorueda.hexastock` (full tree: [architecture map](../../architecture/ARCHITECTURE-MAP.md)):

| Package | Responsibility in the sale |
| --- | --- |
| `portfolio.domain` | `Portfolio`, `Holding`, `Lot` and `SellResult`: business rules in plain Java |
| `shared.domain` | `Money`, `Price`, `ShareQuantity` and `Ticker`: values any feature can use |
| `portfolio.application` | The use case (`port.in`), the service, and the ports it needs (`port.out`) |
| `portfolio.adapter.in.web` | Controller, DTOs and portfolio error mapping |
| `portfolio.adapter.out.persistence` | `jpa` (MySQL) and `mongodb` mapping and persistence |
| `marketdata` | Stock prices: `GetStockPriceUseCase` and the providers in `adapter.out.provider` |
| `bootstrap` | Wiring (`SpringAppConfig`) and the retry aspect |

The dependency direction and runtime call direction are different. The service calls a persistence adapter at runtime, but the adapter's source code depends on the application's port interface.

![Dependency map: REST and persistence adapters depend on the portfolio application; the application depends on the domain and on market data's GetStockPriceUseCase; bootstrap wires them](../../../.gitbook/assets/sell-architecture-overview.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-architecture-overview.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-architecture-overview.puml)

## Translate one request

Endpoint: **`POST /api/portfolios/{id}/sales`**. Assume the portfolio holds our two example lots and the price provider returns 150.00. The client sends the ticker and quantity, **not the price**.

```json
{
  "ticker": "AAPL",
  "quantity": 12
}
```

The sell endpoint in [PortfolioRestController.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioRestController.java):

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

The controller depends on `PortfolioStockOperationsUseCase`, the **inbound port**. Spring injects the service behind it.

![REST controller validates value objects, calls the inbound port and maps SellResult to a 200 response](../../../.gitbook/assets/sell-http-to-port.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-http-to-port.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-http-to-port.puml)

## Translate the result back

`SaleResponseDTO` turns each `Money` into a `BigDecimal`. The response is **200 OK** with this body:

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

`example-portfolio-id` stands for the real ID. These numbers need the stated lots and a fixed price; the `mockfinhub` provider returns random prices.

**Source to inspect:** [SaleResponseDTO.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/SaleResponseDTO.java).

## Checkpoint

A client sends quantity `0`. Does the service load a portfolio? Where is the quantity rejected, and why does the domain retain its own check?

**Check your answer:** `ShareQuantity.positive(...)` throws before the inbound-port call, so the service does not load anything. The aggregate retains its check because another adapter or a Java caller could pass `ShareQuantity.ZERO`.

---

[Previous](SELL-STOCK-03-FIFO.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 5](SELL-STOCK-05-ORCHESTRATION.md)
