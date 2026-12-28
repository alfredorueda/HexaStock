# Instructor guide for one sale in two architectures

Use this with the [classroom agenda](Agenda.md) and [the two sale diagrams](../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md). Open the [layered version](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md) alongside `main`. Keep the sale and the prices fixed while you change branches.

## Start with the decision

Alice bought 10 AAPL at 100.00 each, then 5 at 120.00. She sells 12 at 150.00. Ask the class which lots she draws from and how much she paid for the shares she sells.

Under first in, first out (FIFO), all ten shares from the first lot go first. The next two cost 120.00 each. The cost basis is 1240.00, proceeds are 1800.00 and profit is 560.00. Three shares from the second lot remain.

## Show the layered version first

Open `PortfolioStockOperationsService.sellStock`. Stop at `portfolio.sell(...)`. Ask students to find the loop that consumes the lots.

1. `Portfolio.sell` checks the quantity, finds the holding and credits the proceeds after a successful sale.
2. `Holding.sell` checks that Alice has enough shares before changing any lot. It walks the lots in order, adds up their cost and removes empty lots.
3. `Lot.reduce` protects the remaining quantity. `SellResult.of` derives the profit.

Now point to `@Entity` on all three entities. Ask what would happen if Alice tried to sell 16. The holding rejects the sale. The JPA annotations tell Hibernate how to store the objects. The objects themselves make the decision.

## Switch to the hexagonal version

Find the same call to `portfolio.sell(...)` and the same loop in `Holding.sell`. Then compare how the service gets and saves the portfolio.

| Step | Layered branch | Hexagonal branch with JPA |
|---|---|---|
| Enter the use case | The controller calls the service class. | The controller calls the service through `PortfolioStockOperationsUseCase`. |
| Load the portfolio | A Spring Data repository returns a managed entity. | The application owns `PortfolioPort`. The JPA adapter maps stored data to a separate domain object. |
| Get a price | The service calls `StockPriceService`. | The service calls the market-data feature through `GetStockPriceUseCase`. |
| Apply the sale | `Portfolio`, `Holding` and `Lot` enforce the rules. | The same objects enforce the same rules. |
| Store the result | JPA tracks changes to the managed portfolio. | The service calls `savePortfolio` to persist the domain copy. |

Both services explicitly record the sale in the history. The service owns the database transaction on both branches.

## Test the claim

Run this in each checkout with JDK 25.

```bash
./mvnw test -Dtest=PortfolioTest,AggregateRootOnlyTest
```

Ask students to find two tests in `PortfolioTest`. The successful sale checks the remaining lot and its price. The rejected sale checks cash and both lot quantities. The tests call the aggregate directly, so a database rollback cannot explain why the rejected sale leaves the state intact. `AggregateRootOnlyTest` checks the visibility of the methods that change holdings and lots.

For the next step, start Docker and run `./mvnw test -Dtest=PortfolioTradingRestIntegrationTest`. Find the sale of 12 shares with a fixed price. The HTTP response and a subsequent holdings request also exercise the persistence path. A domain test alone cannot check how Hibernate reloads the lots.

## Close with two questions

**Could we practice Domain-Driven Design (DDD) in a layered application?** Yes. Both versions use tactical DDD patterns. The portfolio is an aggregate root, holdings and lots have identity, and value objects express prices, quantities and money. These patterns illustrate one part of DDD. Choosing the language and boundaries of a business model also involves learning from domain experts.

**Could a hexagonal application have an anemic model?** Yes. Imagine keeping every port but moving all the rules into the service and leaving the entities with only data accessors. The arrows in the architecture diagram could stay the same while responsibility for the sale changed completely.

Leave students with three questions they can use on another project. Who makes the business decision? Who owns the persistence interface? Which classes describe the stored data?
