# 7. Protect consistency

**Goal:** Distinguish business invariants, transactions and concurrency.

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

The import is `jakarta.transaction.Transactional`. Spring applies it through the managed proxy, so creating the service with `new` in a unit test does not activate it.

`save(...)` is not the commit. The portfolio and transaction writes commit together when the use-case method returns, or roll back together if an unchecked exception escapes. The quote request is not part of that commit: a rollback cannot undo a provider call.

## JPA: serialize access to the portfolio

The JPA lookup in [JpaPortfolioSpringDataRepository.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/springdatarepository/JpaPortfolioSpringDataRepository.java) uses:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM PortfolioJpaEntity p WHERE p.id = :id")
Optional<PortfolioJpaEntity> findByIdForUpdate(@Param("id") String id);
```

`JpaPortfolioRepository.getPortfolioById(...)` calls that lookup. The row lock blocks other writers that use the same lookup, until the transaction ends. The method name alone does nothing: the annotation and an active transaction do the work.

For example, two requests both want 10 of the same 10 shares. They must not both succeed using the original state. The lock makes the second request wait, then the domain checks the updated inventory.

The quote is fetched while the lock is held, so a slow provider holds the lock longer.

## MongoDB: detect conflicts and retry

The MongoDB adapter uses `@Version` on `PortfolioDocument` and remembers the version it loaded, so a stale write fails instead of silently replacing newer state. `MongoPersistenceConfig` supplies a `MongoTransactionManager`; transactions across portfolio and history documents need a MongoDB replica set.

`@RetryOnWriteConflict` (a plain annotation in `shared.application`) marks the use-case method. [RetryOnWriteConflictAspect.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) wraps the transaction, so a retry repeats the **whole** operation in a new transaction: reload, fetch price, evaluate rules and save. It makes **3 total attempts** by default, 50 ms apart; if all fail, the last exception is thrown.

A retry may use a different market price. It is not HTTP idempotency: sending a committed request again can sell again.

Go further later with [Concurrency Control](../CONCURRENCY-PESSIMISTIC-LOCKING.md).

## Checkpoint

Describe the outcome when two clients each try to sell all 15 initial shares. Why would `@Transactional` without either locking or conflict detection be insufficient?

**Check your answer:** With the concurrency protocol, one sale can commit and the other must evaluate the depleted state, or retry and then reject it. A transaction alone does not prevent two read–modify–write operations from making decisions on the same original inventory and losing an update.

---

[Previous](SELL-STOCK-06-PERSISTENCE.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 8](SELL-STOCK-08-ERRORS.md)
