package io.github.alfredorueda.hexastock.configuration;

import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The retry aspect on its own, without Spring Boot or a database.
 *
 * <p>The probe methods throw the exceptions Spring uses when MySQL gives up on a row
 * lock: {@link CannotAcquireLockException} for a deadlock and
 * {@link PessimisticLockingFailureException} for a lock wait timeout.</p>
 */
@Tag("fast")
@DisplayName("RetryOnWriteConflictAspect")
class RetryOnWriteConflictAspectTest {

    private RetryProbeService probeService;

    @BeforeEach
    void setUp() {
        RetryProbeService target = new RetryProbeService();
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new RetryOnWriteConflictAspect());
        probeService = factory.getProxy();
    }

    @Test
    @DisplayName("retries the full annotated method up to success")
    void retriesAnnotatedMethod() {
        String result = probeService.succeedsOnThirdAttempt();

        assertThat(result).isEqualTo("ok");
        assertThat(probeService.attempts()).isEqualTo(3);
    }

    @Test
    @DisplayName("stops after max attempts when conflict persists")
    void stopsAfterMaxAttempts() {
        assertThatThrownBy(() -> probeService.alwaysConflicts())
                .isInstanceOf(CannotAcquireLockException.class);

        assertThat(probeService.attempts()).isEqualTo(3);
    }

    @Test
    @DisplayName("retries when the conflict is the cause of another exception")
    void retriesWrappedConflict() {
        String result = probeService.wrappedConflictOnFirstAttempt();

        assertThat(result).isEqualTo("ok");
        assertThat(probeService.attempts()).isEqualTo(2);
    }

    @Test
    @DisplayName("does not retry other exceptions")
    void doesNotRetryOtherExceptions() {
        assertThatThrownBy(() -> probeService.failsWithBusinessError())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("not a conflict");

        assertThat(probeService.attempts()).isEqualTo(1);
    }

    static class RetryProbeService {

        private final AtomicInteger attempts = new AtomicInteger();

        int attempts() {
            return attempts.get();
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String succeedsOnThirdAttempt() {
            if (attempts.incrementAndGet() < 3) {
                throw new CannotAcquireLockException("deadlock");
            }
            return "ok";
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String wrappedConflictOnFirstAttempt() {
            if (attempts.incrementAndGet() < 2) {
                throw new IllegalStateException("wrapper", new PessimisticLockingFailureException("lock wait timeout"));
            }
            return "ok";
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String failsWithBusinessError() {
            attempts.incrementAndGet();
            throw new IllegalArgumentException("not a conflict");
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String alwaysConflicts() {
            attempts.incrementAndGet();
            throw new CannotAcquireLockException("deadlock");
        }
    }
}
