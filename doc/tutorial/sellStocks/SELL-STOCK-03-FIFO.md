---
description: Trace every lot mutation and explain the invariants.
---

# 3. Follow the FIFO algorithm

![Stage 3 of 9](../../../.gitbook/assets/sell-path-3.png)

**Time:** 15–20 min.

## Enter through Portfolio

From [Portfolio.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/cat/gencat/agaur/hexastock/portfolio/domain/Portfolio.java), without Javadoc:

```java
public SellResult sell(Ticker ticker, ShareQuantity quantity, Price price) {
    // ShareQuantity allows zero for domain state (e.g. depleted lots, arithmetic results).
    // Operational commands like sell require strictly positive quantities.
    // See ShareQuantity Javadoc — "Design Note: Why Zero Is Allowed".
    if (!quantity.isPositive()) {
        throw new InvalidQuantityException("Quantity must be positive");
    }

    if (!holdings.containsKey(ticker)) {
        throw new HoldingNotFoundException("Holding not found in portfolio: " + ticker);
    }

    Holding holding = holdings.get(ticker);
    SellResult result = holding.sell(quantity, price);
    balance = balance.add(result.proceeds());

    return result;
}
```

The order matters: reject an invalid quantity, locate the holding, execute the sale, then credit proceeds. If the holding rejects an oversized request, the balance update is never reached.

## Trace Holding one iteration at a time

The algorithm in [Holding.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/cat/gencat/agaur/hexastock/portfolio/domain/Holding.java):

```java
public SellResult sell(ShareQuantity quantity, Price sellPrice) {
    if (getTotalShares().isLessThan(quantity)) {
        throw new ConflictQuantityException(
                "Not enough shares to sell. Available: " + getTotalShares().value()
                        + ", Requested: " + quantity.value());
    }

    Money proceeds = sellPrice.multiply(quantity);
    Money costBasis = Money.ZERO;
    ShareQuantity remaining = quantity;

    Iterator<Lot> iterator = lots.iterator();
    while (remaining.isPositive() && iterator.hasNext()) {
        Lot lot = iterator.next();
        ShareQuantity take = lot.getRemainingShares().min(remaining);
        costBasis = costBasis.add(lot.calculateCostBasis(take));
        lot.reduce(take);
        remaining = remaining.subtract(take);
        if (lot.isEmpty()) {
            iterator.remove();
        }
    }

    return SellResult.of(proceeds, costBasis);
}
```

The availability check runs **before any mutation**, so a rejected sale changes no lot.

For the 12-share example, each iteration takes from one lot:

![Iteration 1 takes all 10 shares of Lot 1 and removes it; iteration 2 takes 2 from Lot 2, leaving 3; cost basis 1240.00](../../../.gitbook/assets/sell-fifo-lot-by-lot.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-fifo-lot-by-lot.svg)

`iterator.remove()` safely removes the current depleted lot during traversal. `Lot.calculateCostBasis(take)` multiplies its purchase price by `take`; `Lot.reduce(take)` rejects a reduction greater than the remaining quantity and subtracts it. These methods live in [Lot.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/cat/gencat/agaur/hexastock/portfolio/domain/Lot.java).

## Where does FIFO order come from?

The loop follows the list order; it does not sort during a sale. Ordinary purchases append lots. When rebuilding a holding from persistence, `addLotFromPersistence(...)` inserts each lot in `purchasedAt` order, whatever order the adapter supplies. Equal timestamps have no tie-breaker; see [invariants and their limits](../../domain-review/01-INVARIANTS-AND-LIMITS.md).

## Understand the boundary's limits

{% hint style="warning" %}

**Use the root.** The intended entry point is `Portfolio.sell(...)`. But `getHolding()` returns the real `Holding`, so Java cannot stop a service from calling `holding.sell(...)` directly. That would reduce shares without crediting cash.

{% endhint %}

The [invariants page](../../domain-review/01-INVARIANTS-AND-LIMITS.md) has the full analysis.

When the last lot is sold, the loop removes the lot. `Portfolio.sell(...)` does **not** remove the now-empty holding from the portfolio map.

## Checkpoint

Trace a request for 16 shares from the initial 15-share holding. Then explain what remains in the portfolio after selling exactly 15 shares.

<details>

<summary>Check your answer</summary>

The 16-share request throws `ConflictQuantityException` before any lot or balance changes. Selling 15 removes both lots, credits **2250.00**, and leaves an empty holding in the portfolio.

</details>

---

[Previous](SELL-STOCK-02-DOMAIN-TEST.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
