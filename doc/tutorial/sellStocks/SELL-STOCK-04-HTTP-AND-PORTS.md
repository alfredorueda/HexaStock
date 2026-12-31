---
description: Map a request onto the ports and feature packages.
---

# 4. Cross the HTTP boundary

![Stage 4 of 9](../../../.gitbook/assets/sell-path-4.png)

**Time:** 10–15 min.

Alice’s browser sends the stock symbol `AAPL` and the quantity `12`. The price of 150.00 that you supplied in the Java test is missing. Follow the [request](#translate-one-request) to see what the controller passes on. Stage 5 will show where the price comes from.

## Map the packages to responsibilities

On your first pass, locate `portfolio.adapter.in.web` and `portfolio.application`. The other rows are here for reference. All these packages sit under `io.github.alfredorueda.hexastock` in the [architecture map](../../architecture/ARCHITECTURE-MAP.md).

| Package | Responsibility in the sale |
| --- | --- |
| `portfolio.domain` | `Portfolio`, `Holding`, `Lot` and `SellResult`: business rules in plain Java |
| `shared.domain` | `Money`, `Price`, `ShareQuantity`, `Ticker` and `UserId`: values any feature can use |
| `portfolio.application` | The use case (`port.in`), the service, and the ports it needs (`port.out`) |
| `portfolio.adapter.in.web` | Controller, DTOs and portfolio error mapping |
| `portfolio.adapter.out.persistence` | `jpa` (MySQL) and `mongodb` mapping and persistence |
| `marketdata` | Stock prices: `GetStockPriceUseCase` and the providers in `adapter.out.provider` |
| `bootstrap` | Wiring (`SpringAppConfig`), security and the retry aspect |

The dependency direction and runtime call direction are different. The service calls a persistence adapter at runtime, but the adapter's source code depends on the application's port interface.

![Dependency map: adapters depend on the portfolio application, which depends on the domain and on market data's GetStockPriceUseCase](../../../.gitbook/assets/sell-architecture-overview.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-architecture-overview.svg)

## Translate one request

Endpoint: **`POST /api/portfolios/{id}/sales`**. Assume the portfolio holds our two example lots and the price provider returns 150.00. The client sends the ticker and quantity, **not the price**. To try it yourself, [sign in first](../../frontend/02-SIGNING-IN.md); [calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http) does it for you.

```json
{
  "ticker": "AAPL",
  "quantity": 12
}
```

This excerpt from [PortfolioRestController.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioRestController.java) assumes a valid portfolio ID and omits the `checkedId` call.

```java
@PostMapping("/{id}/sales")
public ResponseEntity<SaleResponseDTO> sellStock(Principal principal,
                                                @PathVariable String id,
                                                @RequestBody SaleRequestDTO request) {
    SellResult result = portfolioStockOperationsUseCase.sellStock(
            userOf(principal),
            PortfolioId.of(id),
            Ticker.of(request.ticker()),
            ShareQuantity.positive(request.quantity()));
    return ResponseEntity.ok(
            new SaleResponseDTO(id, request.ticker(), request.quantity(), result));
}
```

The controller depends on `PortfolioStockOperationsUseCase`, the **inbound port**. Spring injects the service behind it. `Principal` is the signed-in user: Spring Security has already checked the token, and `userOf(principal)` turns it into a `UserId`.

![The controller builds value objects, calls the inbound port and maps SellResult to 200](../../../.gitbook/assets/sell-http-to-port.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-http-to-port.svg)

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

<details>

<summary>Check your answer</summary>

`ShareQuantity.positive(...)` throws before the inbound-port call, so the service does not load anything. The aggregate retains its check because another adapter or a Java caller could pass `ShareQuantity.ZERO`.

</details>

---

[Previous](SELL-STOCK-03-FIFO.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 5](SELL-STOCK-05-ORCHESTRATION.md)
