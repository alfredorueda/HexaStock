# MongoDB Adapter: Version Tracking and Retry Reference

**Scope:** the implementation on `main`. For a first explanation, read [the concurrency introduction](tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md) and [the retry lesson](tutorial/concurrency/MONGODB-RETRIES.md).

## Locate each responsibility

The portfolio's MongoDB classes live in `portfolio/adapter/out/persistence/mongodb`, split into `config`, `document`, `mapper`, `repository` and `springdatarepository` sub-packages.

| Location | Responsibility |
|---|---|
| `portfolio.application.port.out.PortfolioPort` | Portfolio persistence capability. |
| `portfolio.application.port.out.TransactionPort` | Financial transaction persistence capability. |
| `MongoPortfolioRepository` | Implements the portfolio port and tracks expected versions. |
| `MongoTransactionRepository` | Implements the transaction-record port. |
| `PortfolioDocument` | Persisted portfolio, including Spring Data `@Version`. |
| `PortfolioDocumentMapper` | Converts domain state to and from documents; accepts an explicit version for saving. |
| `MongoPersistenceConfig` | Supplies `MongoTransactionManager` under the `mongodb` profile. |
| `RetryOnWriteConflictAspect` (`bootstrap`) | Repeats annotated use-case invocations according to the configured policy. |

Documents embed holdings and lots; financial transactions use their own representation. The domain remains unaware of MongoDB version fields.

## Track the version across mapping

In the normal transactional read-modify-write path, the adapter remembers each version in a map bound to `TransactionSynchronizationManager`:

![The adapter remembers version 4 on read and saves only if the version is still 4](../.gitbook/assets/mongodb-version-tracking.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/concurrency/diagrams/Rendered/mongodb-version-tracking.svg)

Keeping the version that was read is essential. Looking up the newest version immediately before saving an old calculation would not make that calculation correct.

## Understand the fallback's limit

If no version is remembered, `resolveExpectedVersion` reads a version from storage. `rememberVersion` does nothing when transaction synchronization is unavailable. This fallback exists in the code, but it is not equivalent to preserving the original version across an arbitrary detached read-modify-write.

The concurrency reasoning therefore relies on the normal transactional use-case path. `getPortfoliosOf` maps documents without populating this version context; it should not be treated as a substitute for the intended update-loading path.

## Retry policy and wiring

`@RetryOnWriteConflict` is a custom annotation in `shared.application`. It has no framework imports; the use cases also use Jakarta `@Transactional`. `RetryOnWriteConflictAspect`, in the `bootstrap` package, implements the retry and orders it outside the transaction interceptor. It uses `RetryPolicy` and `RetryTemplate` from Spring Framework 7 (`org.springframework.core.retry`). The project does not use the separate Spring Retry library.

By default the aspect makes **up to three attempts**, waiting **50 ms** between them. It inspects nested causes for Spring concurrency failures, MongoDB write conflict 112 or `TransientTransactionError`. An `UnknownTransactionCommitResult` label takes precedence and stops replay. A write conflict (112) that exhausts the attempts becomes a Spring concurrency failure. Other runtime exceptions retain their type. See the [retry lesson](tutorial/concurrency/MONGODB-RETRIES.md).

An annotation does not establish replay safety on its own. Review external effects, quote freshness, transaction propagation and the behavior when attempts are exhausted. The current mechanism is not HTTP request deduplication.

## Runtime configuration

Activate `mongodb` with one price-provider profile, for example `mongodb,mockfinhub`. The profile disables relational auto-configuration. It sets `spring.mongodb.uri` (older Spring Boot versions call it `spring.data.mongodb.uri`) to this default:

```text
mongodb://localhost:27017/hexaStock?replicaSet=rs0
```

Override it with the `SPRING_DATA_MONGODB_URI` environment variable. For a local single-node replica set whose advertised address is unreachable from the host, `directConnection=true` can help. Changing ports alone does not require changing the topology options. The bundled Compose service uses MongoDB 7.0 and initializes `rs0`; tests use a Testcontainers replica set. These learning configurations are distinct from a deployment and availability design.

## Evidence to inspect

| Test | What it contributes |
|---|---|
| `MongoPortfolioRepositoryContractTest` | Portfolio port behavior against MongoDB. |
| `MongoTransactionRepositoryContractTest` | Transaction-record port behavior. |
| `MapperTest` | Representation conversions, including version mapping. |
| `MongoOptimisticLockingTest` | Controlled competing updates and conflict detection. |
| `RetryOnWriteConflictAspectTest` | Retry success, attempt limits and policy behavior. |
| `RetryOnWriteConflictMongoIntegrationTest` | Concurrent deposits that force stale initial reads and require retries. |
| `RetryOnWriteConflictJpaIntegrationTest` | The comparable JPA scenario, expecting no extra attempts in that test. |

Equal test counts do not imply equal confidence. Compare exercised behaviors and assertions, especially rollback and failure cases.

With JDK 25 and Docker running, from the repository root:

```bash
./mvnw test "-Dtest=Mongo*Test"
./mvnw test "-Dtest=RetryOnWriteConflictAspectTest,RetryOnWriteConflictMongoIntegrationTest,RetryOnWriteConflictJpaIntegrationTest"
```

The first command runs the three `Mongo` tests of the table and the one for the `identity` feature. It does not run the MongoDB `MapperTest`. That test and `RetryOnWriteConflictAspectTest` need no Docker; both run with `./mvnw test -Dgroups=fast`.

## Review or reproduce the design

As practice, first describe the race with two deposits. Then map each responsibility above to a class and a test. Verify that a rejected attempt rolls back before a new attempt reads state, and that version context is cleaned up after completion.

Do not retry only a stale save, substitute a fresh version into a stale calculation, or assume the aspect validates external side effects. These are the central correctness questions to explain in a review.

[Back to the retry lesson](tutorial/concurrency/MONGODB-RETRIES.md) · [Source: MongoPortfolioRepository](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/mongodb/repository/MongoPortfolioRepository.java) · [Source: retry aspect](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/RetryOnWriteConflictAspect.java) · [ADR-016](architecture/adr/ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md)
