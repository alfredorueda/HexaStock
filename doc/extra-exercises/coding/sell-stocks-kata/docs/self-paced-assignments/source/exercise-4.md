---
title: "Exercise 4 — Two sales at the same time"
subtitle: "One transaction per use case and a lock on the aggregate, proved by a test with two threads"
footer: "Sell Stocks Kata — Exercise 4"
lang: en
---

**Goal:** show with a test that two sales of the same portfolio at the same moment can lose money or sell shares that do not exist, then fix it with one transaction per use case and a lock on the aggregate.

- **You start from:** your repository at tag `ex3`: Spring Boot, the REST and JPA adapters on H2, about 113 green tests and 13 architecture rules.
- **You finish with:** a concurrency test that is red on the Exercise 3 code and green after the fix, a transactional application service, a JPA adapter that locks what it loads, 16 architecture rules, about 147 test runs, and the tag `ex4`.
- **Time:** a first session (2 h) for Steps 1 to 3, and about 2 h more for Steps 4 to 6.

## What this exercise adds

The domain does not change. The ports do not change. The production code gets one annotation on the service and one query in the JPA adapter. Most of your work is the test that proves those two lines are needed.

![Two threads call the use case. The yellow frame is the transaction the service owns; the JPA adapter locks the row it loads.](images/ex4-what-changes.png){width=80%}

## Why two correct sales can be wrong together

Alice owns 15 AAPL: 10 bought at 100.00, then 5 at 120.00. Her cash is 0.00. Two requests arrive at the same moment, and each one sells 5.

Each request loads Alice, asks the price, sells on its own copy of the portfolio, and saves. Both copies start from 15 shares and cash 0.00, and both end with cash 750.00. The second save overwrites the first. Alice should have 1500.00; the database says 750.00. One sale is lost.

![Before the fix: both sales read the same state, and the second save wins.](images/ex4-race-before.png){width=66%}

No rule in `Portfolio` is wrong. Each copy passed every rule, but on **old data**. With two sales of 12 it gets worse: both copies see 15 shares, and 24 shares are sold out of 15.

Three protections work together, each with its own job:

| Protection | Its job | In your code |
|---------------|--------------------------------------------|--------------------------|
| A domain rule | Rejects a sale bigger than the holding | `Portfolio.sell` (Exercise 1) |
| A transaction | Makes the changes of one use case commit or roll back together | `@Transactional` on the service (Step 2) |
| A lock | Makes a second use case wait instead of deciding on old data | `findByIdForUpdate` in the JPA adapter (Step 3) |

**The aggregate is the unit of locking.** You lock one row: the portfolio, the root. Not the holdings, not the lots. That is enough because of the boundary from Exercise 1: only `Portfolio` can change a `Holding` or a `Lot`, and every use case loads `Portfolio` through one port method. Lock the root, and the whole aggregate is yours until you commit.

## Steps

### Step 1 — Make the race visible (red)

A race that shows up once in a hundred runs proves nothing. Two things make it happen every time:

- **A latch.** Both threads wait at the same gate, and the test opens it once.
- **A slow market.** A test adapter answers 150.00 after 300 ms, like a real one over the network. The pause falls between the load and the save, exactly where the danger is.

Write `SlowStockPriceProvider` in `src/test`, package `cat.tecnocampus.sellstocks`. It implements `StockPriceProviderPort`; its constructor takes a `Price` and a `Duration`. Two `AtomicInteger` fields, `callsNow` and `maxCallsAtOnce`, count the price calls running at once; `mostCallsAtOnce()` reads the maximum and `reset()` clears both.

```{label="SlowStockPriceProvider: the price call"}
@Override
public Price fetchStockPrice(Ticker ticker) {
    maxCallsAtOnce.accumulateAndGet(callsNow.incrementAndGet(), Math::max);
    try {
        Thread.sleep(pause);
        return price;
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException(e);
    } finally {
        callsNow.decrementAndGet();
    }
}
```

Then write `ConcurrentSalesTest` in the same package. It starts the application without the web server, so the use case is the bean Spring made. The slow market replaces the price adapter of `SpringAppConfig`.

```{.long label="ConcurrentSalesTest: the set-up"}
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ConcurrentSalesTest {

    @TestConfiguration
    static class SlowMarket {
        @Bean
        @Primary   // SpringAppConfig already defines a price adapter
        SlowStockPriceProvider slowStockPriceProvider() {
            return new SlowStockPriceProvider(Price.of("150.00"),
                                              Duration.ofMillis(300));
        }
    }

    @Autowired private SellStockUseCase sellStockUseCase; // Spring's bean
    @Autowired private PortfolioPort portfolioPort;       // the JPA adapter
    @Autowired private SlowStockPriceProvider market;
}
```

Add a `@BeforeEach` method that calls `market.reset()`, and a helper `alice()`: create her, deposit 1600.00, buy 10 @ 100.00 and 5 @ 120.00 on the aggregate, save her through `portfolioPort`, return her id. Each repetition gets a new Alice, so the runs do not disturb each other.

This helper starts both sales at the same moment:

```{.long label="ConcurrentSalesTest: two sales behind one latch"}
private List<Future<SellResult>> sellAtTheSameTime(PortfolioId id,
                                                   int first, int second) {
    CountDownLatch startSignal = new CountDownLatch(1);
    try (ExecutorService twoClients = Executors.newFixedThreadPool(2)) {
        Future<SellResult> sale1 = twoClients.submit(() -> {
            startSignal.await();
            return sellStockUseCase.sellStock(id, AAPL,
                                              ShareQuantity.of(first));
        });
        Future<SellResult> sale2 = twoClients.submit(() -> {
            startSignal.await();
            return sellStockUseCase.sellStock(id, AAPL,
                                              ShareQuantity.of(second));
        });
        startSignal.countDown();           // open the gate
        return List.of(sale1, sale2);
    }   // close() waits until both sales have finished
}
```

Now write three tests, each with `@RepeatedTest(10)` instead of `@Test`. Read the final state through `portfolioPort`.

| Test | Sales | Must be true afterwards |
|-----------------------------|----------|--------------------------------------------|
| `twoSmallSalesAreBothKept` | 5 and 5 | Both succeed. Cash 1500.00. One lot left: 5 @ 120.00. |
| `twoBigSalesCannotBothWin` | 12 and 12 | One succeeds; the other failed with `ConflictQuantityException`. Cash 1800.00. One lot: 3 @ 120.00. |
| `theSecondSaleWaits` | 5 and 5 | `market.mostCallsAtOnce()` is 1. |

`Future.state()` answers `SUCCESS` or `FAILED`, and `exceptionNow()` gives the exception of a failed sale.

**Do not put `@Transactional` on this test class.** Alice would stay inside the test's transaction, never committed, and the two threads, with their own connections, would not find her.

Run only the race: `./mvnw -B -ntp test -Dtest=ConcurrentSalesTest`. It takes 10 to 20 s. Expect **30 red runs out of 30**:

- **Sales of 5:** `expected: 1500.00 but was: 750.00`. A lost update.
- **Sales of 12:** sometimes both succeed, an oversell; other times the second crashes with `ObjectOptimisticLockingFailureException`, a `500` over HTTP instead of the `409` of your error contract.
- **The waiting test:** two price calls ran at once.

Keep the messages: they go in your README. For the same README, run the race once more with the two logging options that Step 3 shows, and keep about ten lines of the SQL log.

### Step 2 — One use case, one transaction

In Exercise 3 the service has no transaction, so each adapter call is its own short transaction: the load commits at once, and the save is a new transaction 300 ms later. Make the whole use case one transaction.

```{label="pom.xml: the standard transaction API"}
<!-- The application service uses @Transactional from this API.
     Hibernate already brings it; declare what your code uses. -->
<dependency>
    <groupId>jakarta.transaction</groupId>
    <artifactId>jakarta.transaction-api</artifactId>
</dependency>
```

```{label="PortfolioService: the only change in the application"}
import jakarta.transaction.Transactional;

@Transactional
public class PortfolioService implements CreatePortfolioUseCase,
        GetPortfolioUseCase, DepositUseCase, BuyStockUseCase,
        SellStockUseCase {
    // constructor and use-case methods: unchanged
}
```

**Why Jakarta's annotation, not Spring's?** Both work, and HexaStock makes the same choice as you. `jakarta.transaction.Transactional` is a standard annotation with no Spring class in it, so the application ring still depends only on Java, the domain and one standard API. Spring reads it anyway: it creates the service in `SpringAppConfig` and wraps it in a proxy that begins a transaction before each use case and commits after it. Spring's own annotation has more options (`readOnly`, `isolation`, `timeout`), but the core would depend on Spring. In the Internet Applications Laboratory course (IAL in English, LAI in Catalan) you put Spring's `@Transactional` on a `@Service`: same idea, the service owns the transaction.

Either annotation rolls back on an unchecked exception, and every domain exception is unchecked: a rejected sale changes nothing. In `PortfolioUseCasesTest` you create the service with `new`, so the annotation does nothing there. That is fine: those tests run in one thread.

The JPA adapter keeps Spring's `@Transactional`. Its default propagation, `REQUIRED`, joins a transaction that is already open: inside a use case it joins the use case's transaction; called alone, as in the adapter tests, it opens its own.

Run the race again. **It is still red, 30 out of 30.** The sales of 5 still end with 750.00. H2 runs each transaction at the isolation level `READ COMMITTED`: a transaction sees only committed data, but two transactions can still read the same row at the same time. Both transactions read Alice before either one writes, so both decide on 15 shares. H2 makes the second writer wait for the first commit, then lets it overwrite the row. A transaction groups the writes of one use case; it does not stop another one from deciding on the same old data.

### Step 3 — Lock the aggregate when you load it

Add a locking query to the Spring Data interface of the JPA adapter:

```{.long label="PortfolioSpringDataRepository: load for update"}
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM PortfolioJpaEntity p WHERE p.id = :id")
Optional<PortfolioJpaEntity> findByIdForUpdate(@Param("id") String id);
```

Make `JpaPortfolioRepository.getPortfolioById` call `findByIdForUpdate` instead of `findById`. The port, the service and the mapper do not change. The lock is a decision of the adapter; the service only asks the port for a portfolio.

Hibernate sends `select ... from portfolio ... where id=? for update`. H2 locks the row. Another transaction that asks for it with `for update` waits until the first one commits or rolls back. This is a **pessimistic lock**: it expects a conflict and makes the second sale wait. The optimistic alternative is at the end of this exercise.

**First, try the lock alone.** Remove `@Transactional` from the service for a moment and run the race: still red. The lock now belongs to the adapter's own short transaction, so it is released when `getPortfolioById` returns, before the sale starts. Put the annotation back.

**Now both halves together.** Run the race: 30 green out of 30. Run it twice more to be sure.

![After the fix: the second sale waits for the lock, then decides on fresh data. Yellow bar: sale 1 holds the lock; red bar: sale 2 waits.](images/ex4-race-after.png){width=66%}

Then look at the database. On Windows, run this command in Git Bash, which is installed with Git.

```{label="See the SQL and the transactions"}
./mvnw -B -ntp test -Dtest='ConcurrentSalesTest#twoBigSalesCannotBothWin' \
  -Dlogging.level.org.hibernate.SQL=DEBUG \
  -Dlogging.level.org.springframework.orm.jpa.JpaTransactionManager=DEBUG
```

In each repetition you should find `for update` twice in the same millisecond, once per sale. (A third one comes later: your test reading the final state.) One thread reads the holdings, waits for the price and commits; Hibernate writes its changes as it commits. Only then does the other thread read the holdings: 3 shares left. The domain throws `ConflictQuantityException`, and that transaction rolls back.

In the test report (`target/surefire-reports`), one race took about 0.3 s before the fix and about 0.6 s now. That waiting is the price of a correct balance.

::: note
**H2 gives up after waiting 2 s for a lock** and throws `CannotAcquireLockException`, a `500` for the client; `LOCK_TIMEOUT=10000` in the JDBC URL raises the limit. HexaStock runs the same query on MySQL ([ADR-012](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-012-pessimistic-locking-for-aggregate-consistency.md)).
:::

### Step 4 — Prove the lock in the adapter test

The race proves the whole chain. Add one test to `JpaPortfolioRepositoryTest` for the adapter's own promise: **a load holds the row until the transaction ends.** If someone puts `findById` back, this test names the guilty class. Call it `loadingLocksThePortfolioUntilTheTransactionEnds`:

1. Save a portfolio.
2. In a second thread, open a transaction, load it, count down a latch `firstHasLoaded`, and wait on a latch `firstMayFinish`, so the transaction stays open.
3. In the test thread, open another transaction, run `SET LOCK_TIMEOUT 200` through an autowired `JdbcClient` (wait 200 ms, not 2 s), load the same portfolio and expect `PessimisticLockingFailureException`.
4. In a `finally` block, count down `firstMayFinish`. A red test must never hang.
5. Load once more: now it works.

```{label="JpaPortfolioRepositoryTest: what the lock test needs"}
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Autowired private PlatformTransactionManager transactionManager;

TransactionTemplate transaction = new TransactionTemplate(transactionManager);
transaction.executeWithoutResult(status -> { /* one transaction */ });
```

This test stays out of the port contract: the in-memory adapter has no lock.

### Step 5 — Extend the rules

Rule 4 must now allow `jakarta.transaction`. Add three rules:

| # | Rule | What it forbids |
|-----|---------------------------------------|------------------------------------------|
| 4 | The application uses no framework; `jakarta.transaction` is allowed | Spring's `@Transactional` or `@Service` in the application |
| 14 | Every application service is `@Transactional` (Jakarta) | a new service whose use cases run without a transaction |
| 15 | Inbound adapters do not open transactions | `@Transactional`, of either kind, in `adapter.in` |
| 16 | Only the JPA adapter knows JPA | `jakarta.persistence`, `org.springframework.data` or `org.hibernate` outside `adapter.out.jpa`, such as a `LockModeType` in a port |

```{.long label="HexagonalArchitectureTest: Rule 4 changed, Rule 14 new"}
import jakarta.transaction.Transactional;

@ArchTest
static final ArchRule rule4_applicationUsesNoFramework =
        classes().that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    "java..", "jakarta.transaction..", DOMAIN, APPLICATION)
            .as("Rule 4: the application uses no framework, "
                    + "only the standard jakarta.transaction");

@ArchTest
static final ArchRule rule14_applicationServicesAreTransactional =
        classes().that().resideInAPackage(SERVICE)
            .should().beAnnotatedWith(Transactional.class)
            .as("Rule 14: every application service is @Transactional");
```

Useful pieces for the other two:

- **Rule 15:** `noClasses()` in `ADAPTER_IN`, and the packages `"jakarta.transaction.."` and `"org.springframework.transaction.."`.
- **Rule 16:** a new constant `ADAPTER_OUT_JPA = ROOT + "..adapter.out.jpa.."`, and `resideOutsideOfPackage(...)`.

**Prove every rule:** break it, run `./mvnw verify`, read the red message, undo.

```{label="Ways to break a rule (do it, watch it fail, undo it)"}
// Rules 4 and 14: Spring's annotation instead of Jakarta's
@org.springframework.transaction.annotation.Transactional
public class PortfolioService ...

// Rule 14: no annotation at all on PortfolioService

// Rule 15: on the sell method of PortfolioRestController
@jakarta.transaction.Transactional

// Rule 16: a field in FixedStockPriceAdapter
private jakarta.persistence.LockModeType mode;
```

### Step 6 — README, commit and tag

Add these sections to your `README.md`. Under *Limits I know about*, write two or three limits you noticed, for example: every `GET` also locks the row; H2 gives up after 2 s and answers `500`; the price call runs while the lock is held; H2 is not MySQL.

```{.long label="README.md: Exercise 4 sections"}
## Exercise 4: the race
Alice owns 15 AAPL (10 @ 100.00, then 5 @ 120.00); cash 0.00.
| Test                     | Sales   | Must be true afterwards |
|--------------------------|---------|-------------------------|
| twoSmallSalesAreBothKept | 5 and 5 | ...                     |

## Exercise 4: what I tried
| Code                 | Sales of 5 | Sales of 12 | Calls at once |
|----------------------|------------|-------------|---------------|
| Exercise 3, no fix   | ...        | ...         | ...           |
| Only @Transactional  | ...        | ...         | ...           |
| Only the lock        | ...        | ...         | ...           |
| Transaction and lock | ...        | ...         | ...           |

## Exercise 4: evidence
(about ten lines of the SQL log before and after the fix,
and the time of one race before and after)

## Architecture rules checked by the build
(now 16 rules, each with how you proved it fails)

## Limits I know about
```

```{label="Hand in"}
./mvnw -B -ntp verify
git add .
git commit -m "Exercise 4: two sales at the same time"
git tag ex4
git push origin main --tags
```

## Another way: versions and retries

A lock makes the second sale **wait**. Optimistic locking uses no lock: a `@Version` column grows on every save. When the second sale saves, its version is old, so the save fails, and the use case runs again from the start in a new transaction. HexaStock's MongoDB adapter works like this, with a retry annotation on the use case ([ADR-016](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md)).

Locks suit data that requests often change at once; versions suit data that rarely collides. Either way, the unit is the aggregate: one lock or one version per `Portfolio`, because the aggregate must stay consistent as a whole.

## The rules the build checks

| What must stay true | Checked by |
|-------------------------------------------|---------------------------------------|
| Two sales at once: none lost, no oversell, the second waits | `ConcurrentSalesTest`, 30 runs |
| A load holds the row lock until the transaction ends | `JpaPortfolioRepositoryTest` |
| One use case is one transaction, with the standard annotation | ArchUnit Rules 4 and 14 |
| Controllers never open a transaction | ArchUnit Rule 15 |
| Entities, Spring Data and lock modes stay in the JPA adapter | ArchUnit Rules 11 and 16 |
| Everything from Exercises 1 to 3 still holds | all their tests, unchanged |

## Check yourself

::: checks
| # | Check | Required result | Yours |
|--|-----------|-------------------|-----|
| 1 | `./mvnw -B -ntp verify` on a fresh clone | `BUILD SUCCESS`, around 147 test runs, none failing | |
| 2 | `git diff ex3` on the `domain` package | no change at all | |
| 3 | `git diff ex3` on the rest of `src/main`, comments aside | one import and one annotation in `PortfolioService`, one query in `PortfolioSpringDataRepository`, one call in `JpaPortfolioRepository` | |
| 4 | The race on the Exercise 3 code (your README) | 30 of 30 red; 750.00 instead of 1500.00 | |
| 5 | Remove `@Transactional` from `PortfolioService` | the race is red; Rule 14 fails | |
| 6 | Put `findById` back in `getPortfolioById` | the race and the lock test are red | |
| 7 | The race with the fix, three times | 30 of 30 green each time | |
| 8 | The SQL log of `twoBigSalesCannotBothWin` | in each repetition: `for update` twice, once per sale, and a third time when your test reads the result; the second sale reads the holdings only after the first commit; one rollback | |
| 9 | One repetition in the test report | about 0.3 s before the fix, about 0.6 s after | |
| 10 | Spring's `@Transactional` on a controller method | Rule 15 fails and names the controller | |
| 11 | `HexagonalArchitectureTest` in the report | 16 runs, one per rule | |
:::

## What to hand in

- Your repository, with the tag `ex4` on the commit you hand in.
- `./mvnw -B -ntp verify` green on that commit.
- A `README.md` with the earlier sections, plus the race, the table of what you tried, the evidence before and after the fix, the 16 architecture rules with how you proved each one fails, and the limits you know about.

## Talk about it in class

::: question
With versions and retries instead of a lock, what would the second sale of 12 do? A retry must repeat the whole use case: load, price, sell, save. Why can it not just save again?
:::

::: question
You lock the portfolio row, not the lots. What would go wrong if a new use case changed a `LotJpaEntity` directly, without loading `Portfolio`? What in your design stops that today?
:::

::: question
The price call runs while the lock is held, so a slow market makes everyone wait. Could the service ask for the price before it loads the portfolio? What changes for the business, and what changes for the lock?
:::

::: question
Every load locks, even `GET /api/portfolios/{id}`. HexaStock accepts that. Would you add a second method to `PortfolioPort`, one for reading and one for changing? What would you call them, and which class would choose?
:::

## Where this is in HexaStock

::: note
HexaStock does what you did. Its [`PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsService.java) has `jakarta.transaction.Transactional` on the class, and [`JpaPortfolioSpringDataRepository`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/springdatarepository/JpaPortfolioSpringDataRepository.java) has the same `findByIdForUpdate`. Your new Rule 4 says what its Rule 3 says: the application may use `jakarta.transaction`, and no framework. Read next:

- [Stage 7 of the sell tutorial: protect consistency](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md)
- [Concurrency: two requests, one portfolio](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md), then [coordinate JPA writers](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/concurrency/JPA-LOCKING.md) and [retry MongoDB conflicts](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/concurrency/MONGODB-RETRIES.md)
- [ADR-012: a pessimistic lock for the JPA adapter](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-012-pessimistic-locking-for-aggregate-consistency.md) and [ADR-016: optimistic locking with retry for MongoDB](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md)
:::

## What's next

This is the last exercise of the kata. You built the portfolio feature from the inside out: an aggregate that keeps its rules, a hexagon of ports around it, real adapters plugged in from outside, and a transaction and a lock that keep the aggregate whole when requests overlap. Open HexaStock's `portfolio` package next to your repository: you should recognize every package in it.
