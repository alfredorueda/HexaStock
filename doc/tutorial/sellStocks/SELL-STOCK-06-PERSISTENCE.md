---
description: Explain mapping, identity, FIFO order and query costs.
---

# 6. Save and reload the aggregate

![Stage 6 of 9](../../../.gitbook/assets/sell-path-6.png)

**Time:** 15–20 min.

## Follow the JPA adapter

Alice closes the app and opens it again. She should still have three shares from the second lot. How does the application save enough information to reconstruct that lot?

`PortfolioPort` lives in `portfolio.application.port.out`, not in the domain. [JpaPortfolioRepository.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java) implements it and delegates to `JpaPortfolioSpringDataRepository`.

The save method is short:

```java
public void savePortfolio(Portfolio portfolio) {
    PortfolioJpaEntity jpaEntity = PortfolioMapper.toJpaEntity(portfolio);
    jpaSpringDataRepository.save(jpaEntity);
}
```

The adapter maps the domain object into a separate JPA object graph. Domain classes are not Hibernate entities, so Hibernate does not track their changes.

![JPA adapter maps Portfolio to PortfolioJpaEntity and saves through Spring Data; SQL reaches MySQL inside the surrounding transaction](../../../.gitbook/assets/sell-persistence-adapter.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-persistence-adapter.svg)

## Preserve meaning across the boundary

| Domain | JPA representation |
| --- | --- |
| `PortfolioId` | `PortfolioJpaEntity.id`, a `String` |
| `UserId` owner | `PortfolioJpaEntity.ownerId`, a `String` |
| `Money` balance | `PortfolioJpaEntity.balance`, a `BigDecimal` |
| Holdings indexed by `Ticker` | Collection of `HoldingJpaEntity` |
| `LotId`, quantities and `Price` | `LotJpaEntity` identity and scalar fields |

Loading reverses this translation. [PortfolioMapper.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/mapper/PortfolioMapper.java) rebuilds the aggregate:

```java
public static Portfolio toModelEntity(PortfolioJpaEntity jpaEntity) {
    Portfolio portfolio = new Portfolio(
            PortfolioId.of(jpaEntity.getId()),
            UserId.of(jpaEntity.getOwnerId()),
            jpaEntity.getName(),
            Money.of(jpaEntity.getBalance()),
            jpaEntity.getCreatedAt()
    );
    for (var holdingJpaEntity : jpaEntity.getHoldings()) {
        portfolio.addHolding(HoldingMapper.toModelEntity(holdingJpaEntity));
    }
    return portfolio;
}
```

`HoldingMapper` adds the lots back through `addLotFromPersistence(...)`, which restores purchase order ([Stage 3](SELL-STOCK-03-FIFO.md#where-does-fifo-order-come-from)). When timestamps tie, the adapter must also supply the original relative order. In JPA, `HoldingJpaEntity.setLots` stores each position as `purchaseOrder`. In MongoDB, the array carries that information. Identity values must survive the round trip: a loaded lot is the same purchase batch, not a new purchase.

The constructors that take an id, `addHolding(...)` and `addLotFromPersistence(...)` are public because the mappers live in `portfolio.adapter.out.persistence`. They skip the business rules: `addLotFromPersistence(...)` adds shares without taking any cash. So ArchUnit rule 13 fails the build if any production class outside `portfolio.domain` and the persistence adapters calls them; tests may still build portfolios with them (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)).

The JPA collections use `cascade = ALL` and `orphanRemoval = true`. When the saved graph no longer contains a depleted lot, Hibernate can delete that orphan. [Stage 7](SELL-STOCK-07-CONSISTENCY.md) shows where the writes commit.

## Understand loading cost without guessing guarantees

Rebuilding visits every holding and every lot. With lazy collections and no batching, a cold load can take one portfolio query, one holdings query and one lots query per holding: **2 + H** for **H** holdings. Both collections declare `@BatchSize(size = 30)`, so Hibernate can load the lots of up to 30 holdings in one query: about **2 + ceil(H / 30)**. This is an estimate, **not a guarantee**: measure the real SQL. See [Runtime and verification](../../architecture/RUNTIME-AND-VERIFICATION.md#mapping-is-not-transaction-management).

## Recognize the alternative adapter

The `mongodb` profile selects `MongoPortfolioRepository` and `MongoTransactionRepository`. It stores holdings and lots inside a portfolio document, while history remains in separate transaction documents. The application still uses the same ports and domain objects.

Shared port contract tests run the same checks against both adapters.

## Checkpoint

After selling 12 shares, list the state that must survive save and reload. Explain why testing only the mapper would be insufficient.

<details>

<summary>Check your answer</summary>

Cash must include **1800.00** proceeds; Lot 1 must be absent; Lot 2 must keep its identity, price **120.00** and **3 remaining shares**. A mapper-only test cannot verify cascade/orphan removal, SQL ordering, transaction boundaries or database concurrency.

</details>

**From IAL to ISD** · Now that you have seen both the port and its adapter, [revisit the direction of the persistence dependency](../../architecture/LAI-TO-DSI.md#the-one-big-change-the-persistence-arrow-turns-around).

**Going further (optional)** · What if JPA tracked changes to the portfolio directly? [Trace Alice’s sale through the layered and hexagonal versions](../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) to see which one needs an explicit save and why.

---

[Previous](SELL-STOCK-05-ORCHESTRATION.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 7](SELL-STOCK-07-CONSISTENCY.md)
