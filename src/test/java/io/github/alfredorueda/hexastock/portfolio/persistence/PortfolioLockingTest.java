package io.github.alfredorueda.hexastock.portfolio.persistence;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The row lock of {@link PortfolioRepository#findByIdForUpdate(String)} on a real MySQL.
 *
 * <p>The first two tests run inside the usual test transaction. The last two need two
 * real transactions at the same time, so they switch the test transaction off
 * ({@code Propagation.NOT_SUPPORTED}), open each transaction with a
 * {@link TransactionTemplate} in its own thread, and delete what they committed at the
 * end.</p>
 */
@DisplayName("PortfolioRepository – pessimistic locking (Testcontainers MySQL)")
class PortfolioLockingTest extends AbstractRepositoryTest {

    @Autowired
    private PortfolioRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private static Portfolio portfolioWithCash(int cash) {
        Portfolio portfolio = Portfolio.create("LockTest");
        portfolio.deposit(Money.of(cash));
        return portfolio;
    }

    @Test
    @DisplayName("findByIdForUpdate acquires a pessimistic lock on the row")
    void findByIdForUpdate_acquiresPessimisticLock() {
        Portfolio portfolio = repository.saveAndFlush(portfolioWithCash(1000));
        entityManager.clear();

        Optional<Portfolio> locked = repository.findByIdForUpdate(portfolio.getId());

        // Assert: entity is returned and managed (lock is held within this tx)
        assertThat(locked).isPresent();
        assertThat(locked.get().getId()).isEqualTo(portfolio.getId());
        assertThat(entityManager.getEntityManager().contains(locked.get()))
                .as("Entity should be managed (lock held in current persistence context)")
                .isTrue();
    }

    @Test
    @DisplayName("findByIdForUpdate returns empty for nonexistent ID (no lock acquired)")
    void findByIdForUpdate_nonexistent_returnsEmpty() {
        assertThat(repository.findByIdForUpdate("no-such")).isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("a second findByIdForUpdate waits for the first transaction and sees its change")
    void secondLockWaitsForTheFirstTransaction() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        String id = tx.execute(status -> repository.save(portfolioWithCash(1000)).getId());
        CountDownLatch firstHasTheLock = new CountDownLatch(1);
        CountDownLatch firstMayCommit = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            // First transaction: lock the row, deposit 100, and keep the lock until told to commit.
            Future<?> first = threads.submit(() -> tx.executeWithoutResult(status -> {
                Portfolio portfolio = repository.findByIdForUpdate(id).orElseThrow();
                portfolio.deposit(Money.of(100));
                firstHasTheLock.countDown();
                await(firstMayCommit);
            }));
            await(firstHasTheLock);

            // Second transaction: asks for the same row and deposits 50.
            Future<Money> second = threads.submit(() -> tx.execute(status -> {
                Portfolio portfolio = repository.findByIdForUpdate(id).orElseThrow();
                Money balanceSeen = portfolio.getBalance();
                portfolio.deposit(Money.of(50));
                return balanceSeen;
            }));

            Thread.sleep(500);
            assertThat(second).as("the second transaction must wait while the first holds the lock")
                    .isNotDone();

            firstMayCommit.countDown();
            first.get(10, TimeUnit.SECONDS);

            assertThat(second.get(10, TimeUnit.SECONDS))
                    .as("the second transaction reads the balance the first one committed")
                    .isEqualTo(Money.of(1100));
            Money finalBalance = tx.execute(status -> repository.findById(id).orElseThrow().getBalance());
            assertThat(finalBalance).as("no deposit is lost").isEqualTo(Money.of(1150));
        } finally {
            firstMayCommit.countDown();
            threads.close();   // waits for both transactions to end
            tx.executeWithoutResult(status -> repository.deleteById(id));
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("a plain findById does not wait for the lock and sees the last committed balance")
    void plainReadDoesNotWaitForTheLock() throws Exception {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        String id = tx.execute(status -> repository.save(portfolioWithCash(1000)).getId());
        CountDownLatch firstHasWritten = new CountDownLatch(1);
        CountDownLatch firstMayCommit = new CountDownLatch(1);
        ExecutorService threads = Executors.newSingleThreadExecutor();
        try {
            // First transaction: lock the row and write a new balance, but do not commit yet.
            Future<?> first = threads.submit(() -> tx.executeWithoutResult(status -> {
                Portfolio portfolio = repository.findByIdForUpdate(id).orElseThrow();
                portfolio.deposit(Money.of(100));
                repository.flush();   // the UPDATE reaches MySQL, uncommitted
                firstHasWritten.countDown();
                await(firstMayCommit);
            }));
            await(firstHasWritten);

            // A read-only use case (get portfolio, holdings report) uses findById: no lock.
            Money balanceSeen = tx.execute(status -> repository.findById(id).orElseThrow().getBalance());

            assertThat(balanceSeen)
                    .as("the reader does not wait and does not see uncommitted changes")
                    .isEqualTo(Money.of(1000));

            firstMayCommit.countDown();
            first.get(10, TimeUnit.SECONDS);
        } finally {
            firstMayCommit.countDown();
            threads.close();
            tx.executeWithoutResult(status -> repository.deleteById(id));
        }
    }

    /** Waits for the latch; gives up after 10 seconds so a broken test cannot hang the build. */
    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for the other transaction");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
