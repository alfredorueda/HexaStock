package io.github.alfredorueda.hexastock.bootstrap;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.application.exception.SessionEndedException;
import io.github.alfredorueda.hexastock.identity.application.port.in.RegistrationUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.in.SessionUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.in.SignedIn;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.Password;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The parts of a session that depend on real transactions, run on MySQL and on MongoDB:
 * a deletion that must survive a failed request, and two requests at the same moment.
 */
abstract class AbstractSessionIntegrationTest {

    private static final String PASSWORD = "correct horse battery";

    @Autowired
    private RegistrationUseCase registrationUseCase;

    @Autowired
    private SessionUseCase sessionUseCase;

    @Test
    @DisplayName("an old refresh token closes the session, and the failed request does not undo it")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void anOldTokenClosesTheSession() {
        SignedIn first = signUp();
        SignedIn second = sessionUseCase.refresh(first.refreshToken());
        SignedIn third = sessionUseCase.refresh(second.refreshToken());

        assertThatThrownBy(() -> sessionUseCase.refresh(first.refreshToken()))
                .isInstanceOf(SessionEndedException.class);

        assertThatThrownBy(() -> sessionUseCase.refresh(third.refreshToken()))
                .isInstanceOf(SessionEndedException.class);
    }

    @Test
    @DisplayName("two requests that send the same token at once are both answered, in the same session")
    void twoRefreshesAtOnce() throws Exception {
        SignedIn start = signUp();

        List<Future<SignedIn>> results = atTheSameTime(() -> sessionUseCase.refresh(start.refreshToken()));

        for (Future<SignedIn> result : results) {
            assertThat(result.get().refreshToken().sessionId()).isEqualTo(start.refreshToken().sessionId());
        }
    }

    @Test
    @DisplayName("two people who register the same e-mail address at once get one account")
    @SpecificationRef(value = "US-13.AC-2", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void twoRegistrationsAtOnce() throws Exception {
        EmailAddress email = newEmail();

        List<Future<Object>> results = atTheSameTime(() -> register(email));

        int created = 0;
        for (Future<Object> result : results) {
            try {
                result.get();
                created++;
            } catch (ExecutionException e) {
                assertThat(e.getCause()).isInstanceOf(EmailAlreadyRegisteredException.class);
            }
        }
        assertThat(created).isEqualTo(1);
    }

    private SignedIn signUp() {
        EmailAddress email = newEmail();
        register(email);
        return sessionUseCase.signIn(email, PASSWORD);
    }

    private Object register(EmailAddress email) {
        return registrationUseCase.register(email,
                io.github.alfredorueda.hexastock.identity.domain.DisplayName.of("Alice"), Password.of(PASSWORD));
    }

    private static EmailAddress newEmail() {
        return EmailAddress.of("user-" + UUID.randomUUID() + "@example.com");
    }

    private static <T> List<Future<T>> atTheSameTime(Callable<T> request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Callable<T> released = () -> {
                assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
                return request.call();
            };
            List<Future<T>> results = List.of(executor.submit(released), executor.submit(released));
            start.countDown();
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
            return results;
        }
    }
}
