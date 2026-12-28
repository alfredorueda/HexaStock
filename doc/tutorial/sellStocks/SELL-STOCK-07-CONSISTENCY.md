---
description: Distinguish business invariants, transactions and concurrency.
---

# 7. Protect consistency

![Stage 7 of 9](../../../.gitbook/assets/read-sell-path-7.png)

**Time:** 15–20 min.

## Three protections, three different jobs

| Protection | What it establishes |
| --- | --- |
| Domain rules | A valid state transition, such as rejecting a sale larger than the holding |
| Database transaction | Portfolio changes and the sale record commit or roll back together |
| Concurrency control | Competing requests cannot overwrite each other's changes using stale state |

A unit test of `Portfolio.sell(...)` checks a domain transition, not database atomicity, and a transaction cannot invent a missing business rule.

## Locate the transaction boundary

`PortfolioStockOperationsService` is annotated at class level:

```java
@Transactional
public class PortfolioStockOperationsService
        implements PortfolioStockOperationsUseCase {
    // Use-case methods run through the Spring-managed bean.
}
```

The import is `jakarta.transaction.Transactional`. Spring applies it only to the bean it creates, so creating the service with `new` in a unit test does not activate it.

{% hint style="warning" %}

**`save(...)` is not the commit.** The portfolio and transaction writes commit together when the use-case method returns, or roll back together if an unchecked exception escapes. The quote request is not part of that commit: a rollback cannot undo a provider call.

{% endhint %}

## JPA: serialize access to the portfolio

The JPA lookup in [JpaPortfolioSpringDataRepository.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/springdatarepository/JpaPortfolioSpringDataRepository.java) uses:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM PortfolioJpaEntity p WHERE p.id = :id")
Optional<PortfolioJpaEntity> findByIdForUpdate(@Param("id") String id);
```

`JpaPortfolioRepository.getPortfolioById(...)` calls that lookup. The row lock blocks other writers that use the same lookup, until the transaction ends. The method name alone does nothing: the annotation and an active transaction do the work.

For example, two requests both want the same 10 shares. They must not both succeed using the original state:

![JPA makes the second seller wait for the lock; MongoDB makes it retry; then it gets 409](../../../.gitbook/assets/read-sell-two-sellers.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-two-sellers.svg)

The quote is fetched while the lock is held, so a slow provider holds the lock longer.

## MongoDB: detect conflicts and retry

The MongoDB adapter uses `@Version` on `PortfolioDocument` and remembers the version it loaded, so a stale write fails instead of silently replacing newer state. `MongoPersistenceConfig` supplies a `MongoTransactionManager`.

`@RetryOnWriteConflict` (a plain annotation in `shared.application`) marks the use-case method. [RetryOnWriteConflictAspect.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) wraps the transaction, so a retry repeats the **whole** operation in a new transaction: reload, fetch price, evaluate rules and save. It makes **3 total attempts** by default, 50 ms apart. If the conflict is still there, the client gets **409** `Concurrent Update`.

A retry may use a different market price. Sending the same request again after a commit can sell again.

Go further later with [Concurrency Control](../CONCURRENCY-PESSIMISTIC-LOCKING.md).

## Checkpoint

Describe the outcome when two clients each try to sell all 15 initial shares. Why would `@Transactional` without either locking or conflict detection be insufficient?

<details>

<summary>Check your answer</summary>

With the concurrency protocol, one sale can commit and the other must evaluate the depleted state, or retry and then reject it. A transaction alone does not prevent two read–modify–write operations from making decisions on the same original inventory and losing an update.

</details>

---

[Previous](SELL-STOCK-06-PERSISTENCE.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 8](SELL-STOCK-08-ERRORS.md)
