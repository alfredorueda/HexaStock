# 3. Follow the FIFO algorithm

**Goal:** Trace every lot mutation and explain the invariants.

**Time:** 15–20 min.

## Enter through Portfolio

From [Portfolio.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java), without Javadoc:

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
    Money balanceAfterSale = balance.add(price.multiply(quantity));
    SellResult result = holding.sell(quantity, price);
    balance = balanceAfterSale;

    return result;
}
```

The order matters: reject an invalid quantity, locate the holding, check that the resulting balance fits, execute the sale, then credit the proceeds. If the holding rejects an oversized request, the balance update is never reached.

## Trace Holding one iteration at a time

The algorithm in [Holding.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Holding.java):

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

For the 12-share example:

| Iteration | Take | Cost added | Still to sell | Lot after the step |
| --- | ---: | ---: | ---: | --- |
| Lot 1 | 10 | 1000.00 | 2 | Empty; removed immediately |
| Lot 2 | 2 | 240.00 | 0 | 3 shares remain |

`iterator.remove()` safely removes the current depleted lot during traversal. `Lot.calculateCostBasis(take)` multiplies its purchase price by `take`; `Lot.reduce(take)` rejects a reduction greater than the remaining quantity and subtracts it. These methods live in [Lot.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Lot.java).

![FIFO sale of 12 shares: consume 10 at 100.00 and 2 at 120.00; credit 1800.00 and leave 3 shares](../../../.gitbook/assets/sell-domain-fifo.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-fifo.svg) · [PlantUML source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-domain-fifo.puml)

## Where does FIFO order come from?

The sale walks the list in order. A purchase appends its lot. JPA loads lots by `purchasedAt`, then by `purchaseOrder` for equal times. The holding assigns each purchase its next number while the portfolio is locked. See [invariants and their limits](../../domain-review/01-INVARIANTS-AND-LIMITS.md).

## Understand the boundary's limits

The intended entry point is `Portfolio.sell(...)`. But `getHolding()` returns the real `Holding`, so Java cannot stop a service from calling `holding.sell(...)` directly. That would reduce shares without crediting cash. The [invariants page](../../domain-review/01-INVARIANTS-AND-LIMITS.md) has the full analysis.

When the last lot is sold, the loop removes the lot. `Portfolio.sell(...)` does **not** remove the now-empty holding from the portfolio map.

## Checkpoint

Trace a request for 16 shares from the initial 15-share holding. Then explain what remains in the portfolio after selling exactly 15 shares.

**Check your answer:** The 16-share request throws `ConflictQuantityException` before any lot or balance changes. Selling 15 removes both lots, credits **2250.00**, and leaves an empty holding in the portfolio.

---

[Previous](SELL-STOCK-02-DOMAIN-TEST.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
