---
description: Distinguish business invariants, transactions and concurrency.
---

# 7. Protect consistency

![Stage 7 of 9](../../../.gitbook/assets/sell-path-7.png)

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

In a normal request with no enclosing transaction, Spring tries to commit after the target method returns. Either both writes commit or neither does. An unchecked exception escaping this sale normally triggers rollback. A repository `save` can return before the SQL is sent, and a rollback cannot undo the quote request.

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

![JPA makes the second seller wait for the lock; MongoDB makes it retry; then it gets 409](../../../.gitbook/assets/sell-two-sellers.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-two-sellers.svg)

The quote is fetched while the lock is held, so a slow provider holds the lock longer.

## MongoDB: detect conflicts and retry

The MongoDB adapter uses `@Version` on `PortfolioDocument` and remembers the version it loaded, so a stale write fails instead of silently replacing newer state. `MongoPersistenceConfig` supplies a `MongoTransactionManager`.

`@RetryOnWriteConflict` (a plain annotation in `shared.application`) marks the use-case method. [RetryOnWriteConflictAspect.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) wraps the transaction, so a retry repeats the **whole** operation in a new transaction: reload, fetch price, evaluate rules and save. It allows **up to 3 attempts** by default, with a 50 ms delay between attempts. For a persistent MongoDB write conflict (112), the client gets **409** `Concurrent Update`.

A retry may use a different market price. Sending the same request again after a commit can sell again.

Go further later with [Concurrency Control](../CONCURRENCY-PESSIMISTIC-LOCKING.md).

## Checkpoint

Describe the outcome when two clients each try to sell all 15 initial shares. Why would `@Transactional` without either locking or conflict detection be insufficient?

<details>

<summary>Check your answer</summary>

Given successful quotes and no other activity, only one sale can commit. In the illustrated schedule the other sees the depleted holding, either on its first read or after a retry. A transaction at an isolation level that permits lost updates would not by itself protect a read–modify–write sequence. Serializable execution can also prevent that anomaly, though it may require a retry.

</details>

---

[Previous](SELL-STOCK-06-PERSISTENCE.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 8](SELL-STOCK-08-ERRORS.md)
