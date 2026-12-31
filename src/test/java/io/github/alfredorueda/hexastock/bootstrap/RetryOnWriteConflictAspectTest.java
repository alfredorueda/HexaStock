package io.github.alfredorueda.hexastock.bootstrap;

import com.mongodb.MongoException;
import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
                .isInstanceOf(OptimisticLockingFailureException.class);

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

    @Test
    void exhaustedMongoWriteConflictIsReportedAsConcurrencyFailure() {
        assertThatThrownBy(() -> probeService.mongoFailure(112))
                .isInstanceOf(ConcurrencyFailureException.class)
                .hasRootCauseInstanceOf(MongoException.class);
        assertThat(probeService.attempts()).isEqualTo(3);
    }

    @Test
    void aDifferentMongoFailureIsNeverReportedAsAWriteConflict() {
        assertThatThrownBy(() -> probeService.mongoFailure(11000))
                .isInstanceOf(IllegalStateException.class)
                .hasRootCauseInstanceOf(MongoException.class);
        assertThat(probeService.attempts()).isEqualTo(1);
    }

    @Test
    void retriesAnAbortedMongoTransaction() {
        MongoException failure = new MongoException("transaction aborted");
        failure.addLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL);
        assertThatThrownBy(() -> probeService.wrapped(failure)).hasCause(failure);
        assertThat(probeService.attempts()).isEqualTo(3);
    }

    @Test
    void neverReplaysTheUseCaseWhenTheCommitOutcomeIsUnknown() {
        MongoException failure = new MongoException("commit outcome unknown");
        failure.addLabel(MongoException.UNKNOWN_TRANSACTION_COMMIT_RESULT_LABEL);
        assertThatThrownBy(() -> probeService.wrapped(failure)).hasCause(failure);
        assertThat(probeService.attempts()).isEqualTo(1);
    }

    @Test
    void unknownCommitTakesPrecedenceOverAnOuterConcurrencyException() {
        MongoException failure = new MongoException("commit outcome unknown");
        failure.addLabel(MongoException.UNKNOWN_TRANSACTION_COMMIT_RESULT_LABEL);
        var wrapper = new ConcurrencyFailureException("database failure", failure);
        assertThatThrownBy(() -> probeService.wrapped(wrapper)).hasCause(wrapper);
        assertThat(probeService.attempts()).isEqualTo(1);
    }

    static class RetryProbeService {
        @RetryOnWriteConflict
        void wrapped(RuntimeException failure) {
            attempts.incrementAndGet();
            throw new IllegalStateException("transaction", failure);
        }

        @RetryOnWriteConflict
        void mongoFailure(int code) {
            attempts.incrementAndGet();
            throw new IllegalStateException("transaction", new MongoException(code, "driver failure"));
        }

        private final AtomicInteger attempts = new AtomicInteger();

        int attempts() {
            return attempts.get();
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String succeedsOnThirdAttempt() {
            if (attempts.incrementAndGet() < 3) {
                throw new OptimisticLockingFailureException("conflict");
            }
            return "ok";
        }

        @RetryOnWriteConflict(maxAttempts = 3)
        String wrappedConflictOnFirstAttempt() {
            if (attempts.incrementAndGet() < 2) {
                throw new IllegalStateException("wrapper", new OptimisticLockingFailureException("conflict"));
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
            throw new OptimisticLockingFailureException("conflict");
        }
    }
}
