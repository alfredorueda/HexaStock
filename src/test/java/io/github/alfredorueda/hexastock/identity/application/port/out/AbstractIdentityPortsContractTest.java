package io.github.alfredorueda.hexastock.identity.application.port.out;

import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;
import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;
import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Technology-agnostic contract tests for {@link UserPort} and {@link SessionPort}.
 *
 * <p>Every persistence adapter must pass them, so signing in works the same way on
 * MySQL and on MongoDB. Subclasses provide the ports and the database.</p>
 */
public abstract class AbstractIdentityPortsContractTest {

    /** Far ahead, because a store may delete the sessions that have expired. */
    protected static final Instant NOW = Instant.parse("2126-01-15T10:00:00Z");
    private static final EmailAddress EMAIL = EmailAddress.of("alice@example.com");

    protected abstract UserPort userPort();

    protected abstract SessionPort sessionPort();

    /** Makes the next read come from the database. Only stores with a cache need to do anything. */
    protected void forgetWhatIsInMemory() {
    }

    @Test
    @DisplayName("a user is found by id and by e-mail address with every field")
    protected void user_roundTrip() {
        User alice = user("user-alice", EMAIL);
        userPort().createUser(alice);
        forgetWhatIsInMemory();

        assertThat(userPort().findById(alice.getId())).get().usingRecursiveComparison().isEqualTo(alice);
        assertThat(userPort().findByEmail(EMAIL)).get().usingRecursiveComparison().isEqualTo(alice);
    }

    @Test
    @DisplayName("an unknown user is not found")
    protected void user_unknown() {
        assertThat(userPort().findById(UserId.of("nobody"))).isEmpty();
        assertThat(userPort().findByEmail(EMAIL)).isEmpty();
    }

    @Test
    @DisplayName("the store itself refuses a second user with the same e-mail address")
    protected void user_emailIsUnique() {
        userPort().createUser(user("user-alice", EMAIL));

        assertThatThrownBy(() -> userPort().createUser(user("user-other", EMAIL)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    @DisplayName("two addresses that differ only in an accent are two people")
    protected void user_accentsCount() {
        EmailAddress accented = EmailAddress.of("\u00e1lice@example.com");
        userPort().createUser(user("user-alice", EMAIL));
        assertThat(userPort().findByEmail(accented)).isEmpty();

        userPort().createUser(user("user-other", accented));
        assertThat(userPort().findByEmail(accented)).get().extracting(User::getId).isEqualTo(UserId.of("user-other"));
    }

    @Test
    @DisplayName("a session keeps every field, before and after its token is replaced")
    protected void session_roundTrip() {
        Session session = Session.start(UserId.of("user-alice"), TokenFingerprint.of("first"), NOW, Duration.ofDays(7));
        sessionPort().saveSession(session);
        forgetWhatIsInMemory();
        assertThat(sessionPort().findById(session.getId())).get().usingRecursiveComparison().isEqualTo(session);

        session.replaceToken(TokenFingerprint.of("first"), TokenFingerprint.of("second"), NOW.plusSeconds(1));
        sessionPort().saveSession(session);
        forgetWhatIsInMemory();
        assertThat(sessionPort().findById(session.getId())).get().usingRecursiveComparison().isEqualTo(session);
    }

    @Test
    @DisplayName("a deleted session is gone, and deleting it again is not an error")
    protected void session_delete() {
        Session session = Session.start(UserId.of("user-alice"), TokenFingerprint.of("first"), NOW, Duration.ofDays(7));
        sessionPort().saveSession(session);

        sessionPort().deleteSession(session.getId());
        sessionPort().deleteSession(session.getId());

        assertThat(sessionPort().findById(session.getId())).isEmpty();
        assertThat(sessionPort().findById(SessionId.of("never-existed"))).isEmpty();
    }

    private static User user(String id, EmailAddress email) {
        return new User(UserId.of(id), email,
                io.github.alfredorueda.hexastock.identity.domain.DisplayName.of("Alice"), PasswordHash.of("a-hash"), NOW);
    }
}
