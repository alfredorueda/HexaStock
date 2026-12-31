---
description: Express the sale as an observable domain behavior.
---

# 2. Model and test the aggregate

![Stage 2 of 9](../../../.gitbook/assets/sell-path-2.png)

**Time:** 15–20 min.

## Choose the consistency boundary

Imagine that Alice’s screen shows the correct 3 remaining shares, but her cash balance has stayed the same. A test that only counts shares would pass. Which object can check and update both sides of the sale?

An **aggregate** is a group of objects that must stay consistent together; other code should change it only through its root. Here the root is `Portfolio`. It owns the cash balance and its `Holding` entities; each holding contains `Lot` entities. A sale must keep cash and shares consistent, so application code goes through `Portfolio.sell(...)`. The compiler blocks a direct call from the service because `Holding.sell` is package-private ([Stage 3](SELL-STOCK-03-FIFO.md#let-the-compiler-guard-the-root)).

`Holding` and `Lot` have identities, but they are **not separate aggregate roots**. The historical `Transaction` is a separate aggregate, written by the application service, not a growing list inside `Portfolio`.

![Portfolio contains holdings and lots; Transaction is a separate historical aggregate](../../../.gitbook/assets/sell-domain-model.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-model.svg)

## Read the types before the algorithm

| Type | Role in the sale |
| --- | --- |
| `Ticker` | A validated stock symbol |
| `ShareQuantity` | Whole, non-negative shares; zero can represent depleted state |
| `Price` | Per-share price, normalized to two decimal places |
| `Money` | A monetary amount; negative values can represent a loss |
| `PortfolioId`, `HoldingId`, `LotId` | Identity values with distinct Java types |
| `SellResult` | Immutable result containing proceeds, cost basis and profit |

All of them are **value objects**: immutable records, compared by their content. `Ticker`, `ShareQuantity`, `Price` and `Money` live in `shared.domain`; the rest live in `portfolio.domain`. Both packages are plain Java.

`ShareQuantity.of(0)` is valid state. `ShareQuantity.positive(0)` rejects an invalid command. `Portfolio.sell(...)` also rejects zero, protecting callers that do not enter through HTTP.

For what `SellResult` does *not* check, see [invariants and their limits](../../domain-review/01-INVARIANTS-AND-LIMITS.md).

## Turn the scenario into a test

The existing [PortfolioTest.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java) contains `shouldSellSharesUsingFIFOThroughPortfolioAggregateRoot_GherkinScenario`, annotated with [`US-07.FIFO-2`](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/sell-stocks.feature#L73-L87), the Gherkin scenario it checks. Read that method first.

For a standalone version without hidden test fixtures, you can put this complete class in `src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/SellStockTutorialTest.java` in a practice checkout, next to `PortfolioTest`:

```java
package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SellStockTutorialTest {
    @Test
    void sellsOldestLotsAndCreditsProceeds() {
        Ticker aapl = Ticker.of("AAPL");
        Portfolio portfolio = Portfolio.create(UserId.generate(), "Savings");
        portfolio.deposit(Money.of("10000.00"));
        portfolio.buy(aapl, ShareQuantity.of(10), Price.of("100.00"));
        portfolio.buy(aapl, ShareQuantity.of(5), Price.of("120.00"));
        Money balanceBefore = portfolio.getBalance(); // 8400.00

        SellResult result = portfolio.sell(
                aapl, ShareQuantity.of(12), Price.of("150.00"));

        assertEquals(Money.of("1800.00"), result.proceeds());
        assertEquals(Money.of("1240.00"), result.costBasis());
        assertEquals(Money.of("560.00"), result.profit());
        assertEquals(balanceBefore.add(result.proceeds()), portfolio.getBalance());
        Holding holding = portfolio.getHolding(aapl);
        assertEquals(ShareQuantity.of(3), holding.getTotalShares());
        assertEquals(1, holding.getLots().size());
        Lot survivor = holding.getLots().getFirst();
        assertEquals(Price.of("120.00"), survivor.getUnitPrice());
        assertEquals(ShareQuantity.of(3), survivor.getRemainingShares());
    }
}
```

The class sits in the same package as `Portfolio`, so `Holding`, `Lot` and `SellResult` need no import; the shared value types do. Every portfolio has an owner and a name; here any user will do, because `sell` never asks [who is selling](../../frontend/02-SIGNING-IN.md). The deposit is test setup, not part of the sale. After buying both lots the balance is 8400.00; after the sale it is 10200.00.

## Run the existing tests

From the repository root:

```bash
./mvnw test "-Dtest=PortfolioTest,HoldingTest"
```

If you created the standalone class, run `./mvnw test -Dtest=SellStockTutorialTest`.

The aggregate test checks cash and lots together; `HoldingTest` checks lot consumption alone. Neither needs a database.

**Source to inspect:** [Portfolio.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java).

## Checkpoint

Explain why a test of `Holding.sell(...)` alone cannot verify the complete sale. Then identify the assertions that distinguish the two purchase lots.

<details>

<summary>Check your answer</summary>

A holding cannot observe or credit portfolio cash. The aggregate test checks that cash increases by proceeds and that the surviving lot has price **120.00** and **3 shares**, connecting the financial result to the actual lot state.

</details>

---

[Previous](SELL-STOCK-01-BEHAVIOUR.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 3](SELL-STOCK-03-FIFO.md)
