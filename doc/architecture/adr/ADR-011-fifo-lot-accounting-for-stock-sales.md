# ADR-011: Implement FIFO lot accounting for stock sales in the domain

## Status

Accepted

## Context

When a portfolio holds multiple purchase lots of the same stock (bought at different times and prices), selling shares requires a policy to determine which lots are consumed first. The lot selection policy affects cost basis calculation, profit/loss reporting, and the meaning of the reported result. FIFO is the teaching policy selected by this project; this is not a statement about tax rules.

## Decision

Implement FIFO lot accounting as a core domain rule within the `Holding.sell()` method:

1. Walk the holding’s lot list from the front. New purchases append to the list. When restoring lots, `addLotFromPersistence` orders them by `purchasedAt` and preserves the order it receives for ties.
2. From each lot, take `min(remaining shares of the lot, shares still to sell)`, until nothing is left to sell.
3. Accumulate cost basis from each lot's purchase price proportional to consumed shares.
4. Reduce each lot's remaining quantity.
5. Remove fully depleted lots from the holding.
6. Return a `SellResult` containing total proceeds, cost basis, and profit.

This logic is entirely within the domain layer, with no infrastructure dependency.

## Alternatives considered

- **LIFO (Last-In-First-Out):** Consumes the most recently purchased lots first. The cost basis can differ if the selected lots have different prices. The Gherkin specification explicitly specifies FIFO. Standard alternative.
- **Specific lot identification:** Let the user choose which lots to sell. More flexible but more complex. Not specified in current requirements. Standard alternative.
- **Average cost basis:** Average the cost across all lots. Can produce a different accounting result. Suitability depends on the specified policy. Standard alternative.

## Consequences

**Positive:**
- For a fixed ordered set of remaining lots, quantity and sale price, the result is deterministic.
- The FIFO algorithm is well-understood, auditable, and documented by Gherkin scenarios.
- Business rule is encapsulated in the domain entity, not scattered across services.
- Fully testable without infrastructure.

**Negative:**
- The base application supports FIFO. Lab 2 explores how to choose among policies. A strategy per policy is one way to implement that choice.
- Lot order must survive persistence. JPA uses `@OrderBy("purchasedAt ASC, purchaseOrder ASC")`. The JPA adapter records the relative position within the holding on each save. MongoDB uses array order. The domain keeps this order for tied timestamps. The timestamp has no time zone, so in the hour that is repeated when summer time ends, two lots can end up in the wrong order.
- The example recreates its MySQL schema. A retained database needs a migration before deploying this mapping. Populate `purchase_order` per holding from recorded purchase order. Where that evidence is absent, document a fallback for old ties. Sorting random IDs cannot recover the original order.

## Repository evidence

- `Holding.java`: `sell()` method implements the FIFO algorithm - plans the quantities and calculates the cost oldest-first, then reduces quantities and removes depleted lots
- `sell-stocks.feature`: Two worked scenarios, US-07.FIFO-1 and US-07.FIFO-2, illustrate FIFO; they are not an exhaustive proof
- `PortfolioTradingRestIntegrationTest.java`: `GherkinFifoScenarios` nested class with `@SpecificationRef` values `US-07.FIFO-1` and `US-07.FIFO-2`, using `FixedPriceStockPriceAdapter` for deterministic price control
- `SellResult.java`: record containing `proceeds`, `costBasis`, `profit` returned from sell operations
- `PortfolioTest.java`, `HoldingTest.java`: domain-level tests verifying FIFO behavior

## Relation to other specifications

- **Gherkin:** This ADR documents the decision behind the current FIFO policy in `sell-stocks.feature`. The Gherkin scenarios provide the acceptance criteria; this ADR provides the rationale.
- **OpenAPI:** The `SaleResponse` schema in `openapi.yaml` returns `costBasis`, `proceeds`, and `profit` fields that are computed by the FIFO algorithm.
- **PlantUML:** Sequence diagrams under `doc/tutorial/sellStocks/diagrams/` trace the sell flow through `Portfolio.sell()` → `Holding.sell()` → lot iteration.
