# ADR-016: Detect MongoDB conflicts and retry the use case

## Status

Accepted; implementation and limits clarified against `main`.

## Context

The MongoDB adapter implements the same portfolio and transaction ports as JPA. It stores a portfolio document and separate transaction documents. A sale must not overwrite a concurrent update or commit the portfolio without its transaction record.

## Decision

`PortfolioDocument` carries Spring Data `@Version`. The adapter remembers a loaded version in a transaction-scoped context and uses it when mapping the domain object back to a document. A stale version can cause `OptimisticLockingFailureException`; concurrent MongoDB transactions can also fail with write conflicts.

`MongoTransactionManager` coordinates the document writes in one transaction. HexaStock uses a replica set. MongoDB also supports [multi-document transactions on sharded clusters](https://www.mongodb.com/docs/manual/core/transactions-production-consideration/). A standalone server is insufficient. Concurrency here relies on detecting conflicts and retrying, unlike the JPA adapter’s `SELECT FOR UPDATE`.

Cash and trading operations, and most operations of `identity`, carry the application-owned `@RetryOnWriteConflict`. The bootstrap aspect surrounds the transaction interceptor. For an ordinary call entering the proxied service without an existing transaction, a failed attempt rolls back before a fresh attempt begins. Existing outer transactions can change propagation behavior and must be analyzed separately.

Defaults are **three total attempts** and a fixed **50 ms delay**. Inspect the cause chain for Spring concurrency failures (including JPA), MongoDB write conflict 112 or `TransientTransactionError`. A generic MongoDB error is insufficient. Following the [distinction between transaction and commit retries](https://www.mongodb.com/docs/manual/core/transactions-in-applications/), `UnknownTransactionCommitResult` vetoes a fresh execution of the use case. The aspect does not retry the commit itself.

## Alternatives considered

- Return every conflict immediately: simpler execution, but shifts recovery to the caller.
- Import framework retry annotations into application code: less custom infrastructure, but additional framework coupling.
- Retry only an individual write: can reuse stale decisions and break the intended transaction boundary. The design retries the whole use case instead.

## Consequences

The attempt re-reads state and re-evaluates business rules. It can fail again or now reject the operation for insufficient funds or quantity. Quote lookup is repeated and may return a different price. Internal retry is **not HTTP idempotency**: resending a successful request can execute another trade.

When no original version is present in the transaction context, the adapter can fall back to the current stored version. That fallback does not prove that an arbitrary detached domain object was based on that version. `getPortfoliosOf(owner)` does not populate the same per-portfolio read-version context.

A lost commit reply can require reconciliation. Check the outcome before submitting the operation again. Review any non-transactional side effects before extending the policy.

## Repository evidence

`PortfolioDocument`, `MongoPortfolioRepository`, the repository’s transaction-scoped version map, `RetryOnWriteConflict`, `RetryOnWriteConflictAspect`, and MongoDB transaction configuration define the mechanism. Shared port tests verify selected common behavior; `MongoOptimisticLockingTest` exercises version conflicts.

Since issue #50, [`RetryOnWriteConflictAspect`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) (package `bootstrap`) runs the attempts with the retry support built into Spring Framework 7 (`org.springframework.core.retry`) instead of Spring Retry. The attempt limit is unchanged. The policy now distinguishes an unknown commit outcome from a transient transaction failure. The `@RetryOnWriteConflict` annotation lives in `shared.application`. `RetryOnWriteConflictAspectTest` checks the policy without Docker.

## Relation to other specifications

Read [the retry lesson](../../tutorial/concurrency/MONGODB-RETRIES.md) for the sequence and [the adapter reference](../../mongodb-adapter-optimistic-write-and-retry.md) for source links and verification. [ADR-012](ADR-012-pessimistic-locking-for-aggregate-consistency.md) describes the complementary JPA protocol.
