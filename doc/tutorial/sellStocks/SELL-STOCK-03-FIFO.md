---
description: Trace every lot mutation and explain the invariants.
---

# 3. Follow the FIFO algorithm

![Stage 3 of 9](../../../.gitbook/assets/sell-path-3.png)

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
SellResult sell(ShareQuantity quantity, Price sellPrice) {
    if (getTotalShares().isLessThan(quantity)) {
        throw new ConflictQuantityException(
                "Not enough shares to sell. Available: " + getTotalShares().value()
                        + ", Requested: " + quantity.value());
    }

    Money proceeds = sellPrice.multiply(quantity);
    Money costBasis = Money.ZERO;
    List<ShareQuantity> takes = new ArrayList<>();
    ShareQuantity remaining = quantity;
    for (Lot lot : lots) {
        if (remaining.isZero()) {
            break;
        }
        ShareQuantity take = lot.getRemainingShares().min(remaining);
        costBasis = costBasis.add(lot.calculateCostBasis(take));
        takes.add(take);
        remaining = remaining.subtract(take);
    }

    // Finish all monetary calculations before changing the first lot.
    SellResult result = SellResult.of(proceeds, costBasis);
    Iterator<Lot> iterator = lots.iterator();
    for (ShareQuantity take : takes) {
        Lot lot = iterator.next();
        lot.reduce(take);
        if (lot.isEmpty()) {
            iterator.remove();
        }
    }
    return result;
}
```

`sell` has no access modifier, so it is package-private: only classes in `portfolio.domain` can call it ([see below](#let-the-compiler-guard-the-root)).

The first loop plans the sale without changing any lot. Each entry in `takes` corresponds to a lot in FIFO order. Even when each purchase fits in `Money`, their combined cost can exceed its limit. If this happens, the first lot must still be there. Run `PortfolioTest.costBasisOverflowCannotConsumeAnEarlierLot` to check that property.

The second loop applies the plan. For Alice it takes 10 and then 2. The diagram pairs each reduction with the cost already calculated for it.

![Iteration 1 takes all 10 shares of Lot 1 and removes it; iteration 2 takes 2 from Lot 2, leaving 3; cost basis 1240.00](../../../.gitbook/assets/sell-fifo-lot-by-lot.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-fifo-lot-by-lot.svg)

`iterator.remove()` safely removes the current depleted lot during traversal. `Lot.calculateCostBasis(take)` multiplies its purchase price by `take`; `Lot.reduce(take)` rejects a reduction greater than the remaining quantity and subtracts it. These methods live in [Lot.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Lot.java). `Lot.reduce` is package-private too.

When the last lot is sold, the loop removes the lot. `Portfolio.sell(...)` does **not** remove the now-empty holding from the portfolio map.

## Where does FIFO order come from?

The sale walks the list in order. A purchase appends its lot. JPA loads lots by `purchasedAt`, then by `purchaseOrder` for equal times. MongoDB preserves their order in the array. When the domain rebuilds the list, `addLotFromPersistence(...)` inserts by purchase time and keeps the supplied order for ties. See [invariants and their limits](../../domain-review/01-INVARIANTS-AND-LIMITS.md).

## Let the compiler guard the root

{% hint style="info" %}

**Only the root sells.** `Portfolio.sell(...)` is the only public way to sell. `Holding.buy`, `Holding.sell` and `Lot.reduce` are package-private. `getHolding()` returns the real `Holding`, but code outside `portfolio.domain` cannot buy or sell on it. A call to `holding.sell(...)` in `PortfolioStockOperationsService` is a compile error, which blocks that particular shortcut.

{% endhint %}

Why not `private`? `Portfolio` and `Holding` are different classes. A `private` method in `Holding` is hidden from `Portfolio` too. Package-private is the smallest access that lets the root call its children. Java packages do not nest for access: sub-packages such as `portfolio.domain.transaction` cannot call these methods either.

Two checks keep the design in place:

* `AggregateRootOnlyTest` fails the build if one of these methods becomes public again.
* Rebuilding a stored portfolio uses public methods, because the mappers live in `portfolio.adapter.out.persistence` ([Stage 6](SELL-STOCK-06-PERSISTENCE.md#preserve-meaning-across-the-boundary)): `addHolding`, `addLotFromPersistence` and the constructors that take an id. A rebuild skips the business rules, so ArchUnit rule 13 limits their use in production to `portfolio.domain` and `portfolio.adapter.out.persistence` (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)).

Package access still lets other classes in `portfolio.domain` call those methods. The tests guard specific entry points. Two sales of the same portfolio at the same moment need one more guard: the concurrency control in [Stage 7](SELL-STOCK-07-CONSISTENCY.md). The [invariants page](../../domain-review/01-INVARIANTS-AND-LIMITS.md) lists the limits that remain.

## Checkpoint

Trace a request for 16 shares from the initial 15-share holding. Then explain what remains in the portfolio after selling exactly 15 shares.

<details>

<summary>Check your answer</summary>

The 16-share request throws `ConflictQuantityException` before any lot or balance changes. Selling 15 removes both lots, credits **2250.00**, and leaves an empty holding in the portfolio.

</details>

---

[Previous](SELL-STOCK-02-DOMAIN-TEST.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 4](SELL-STOCK-04-HTTP-AND-PORTS.md)
