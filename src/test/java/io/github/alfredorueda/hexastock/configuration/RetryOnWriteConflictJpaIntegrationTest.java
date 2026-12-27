package io.github.alfredorueda.hexastock.configuration;

import io.github.alfredorueda.hexastock.portfolio.application.CashManagementService;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioLifecycleService;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The retry aspect in the running application, on MySQL.
 *
 * <p>Two deposits on the same portfolio start at the same time. The row lock of
 * {@code findByIdForUpdate} makes the second one wait for the first, so there is no
 * write conflict: each deposit runs exactly once (no retry) and both amounts arrive.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles({"test", "mockfinhub"})
@Import(RetryAttemptCountingTestConfig.class)
@DisplayName("RetryOnWriteConflict integration with JPA")
class RetryOnWriteConflictJpaIntegrationTest {

    @Autowired
    private PortfolioLifecycleService portfolioLifecycleService;

    @Autowired
    private CashManagementService cashManagementService;

    @Autowired
    private RetryAttemptCountingTestConfig.RetryAttemptCounter retryAttemptCounter;

    @BeforeEach
    void resetCounter() {
        retryAttemptCounter.reset();
    }

    @Test
    @DisplayName("concurrent deposits are serialized by pessimistic lock without retry attempts")
    void concurrentDeposits_doNotTriggerRetry() throws Exception {
        String portfolioId = portfolioLifecycleService.createPortfolio("retry-jpa").id();

        runConcurrentDeposits(portfolioId, Money.of(100), Money.of(100));

        assertThat(retryAttemptCounter.get()).isEqualTo(2);
        assertThat(portfolioLifecycleService.getPortfolio(portfolioId).balance())
                .isEqualTo(new BigDecimal("200.00"));
    }

    private void runConcurrentDeposits(String portfolioId, Money firstAmount, Money secondAmount) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(() -> executeDepositWhenReleased(startLatch, portfolioId, firstAmount));
            Future<?> second = executor.submit(() -> executeDepositWhenReleased(startLatch, portfolioId, secondAmount));

            startLatch.countDown();
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private void executeDepositWhenReleased(CountDownLatch startLatch, String portfolioId, Money amount) {
        awaitLatch(startLatch);
        cashManagementService.deposit(portfolioId, amount);
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent start latch timeout");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for concurrent start", exception);
        }
    }
}
