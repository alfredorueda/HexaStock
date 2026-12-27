package io.github.alfredorueda.hexastock.identity.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.application.exception.InvalidCredentialsException;
import io.github.alfredorueda.hexastock.identity.application.exception.SessionEndedException;
import io.github.alfredorueda.hexastock.identity.application.port.in.SignedIn;
import io.github.alfredorueda.hexastock.identity.application.port.out.PasswordHasherPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.RefreshSecretPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.SessionPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.identity.domain.AccessToken;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.Password;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;
import io.github.alfredorueda.hexastock.identity.domain.RefreshToken;
import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;
import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Accounts and sessions with simple in-memory ports and a clock that the test moves.
 *
 * <p>No hashing, no signing and no database: only the decisions of the two services.</p>
 */
@Tag("fast")
@DisplayName("Registering, signing in and staying signed in")
class SessionServiceTest {

    private static final EmailAddress ALICE = EmailAddress.of("alice@example.com");
    private static final String PASSWORD = "correct horse battery";

    private final Map<UserId, User> users = new HashMap<>();
    private final Map<SessionId, Session> sessions = new HashMap<>();
    private final List<PasswordHash> checkedHashes = new ArrayList<>();
    private Instant now = Instant.parse("2026-01-15T10:00:00Z");
    private int secrets;

    private RegistrationService registration;
    private SessionService service;

    @BeforeEach
    void setUp() {
        Clock clock = new Clock() {
            @Override public ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return now; }
        };
        UserPort userPort = new UserPort() {
            @Override public Optional<User> findById(UserId id) { return Optional.ofNullable(users.get(id)); }
            @Override public Optional<User> findByEmail(EmailAddress email) {
                return users.values().stream().filter(user -> user.getEmail().equals(email)).findFirst();
            }
            @Override public void createUser(User user) { users.put(user.getId(), user); }
        };
        SessionPort sessionPort = new SessionPort() {
            @Override public Optional<Session> findById(SessionId id) { return Optional.ofNullable(sessions.get(id)); }
            @Override public void saveSession(Session session) { sessions.put(session.getId(), session); }
            @Override public void deleteSession(SessionId id) { sessions.remove(id); }
        };
        PasswordHasherPort hasher = new PasswordHasherPort() {
            @Override public PasswordHash hash(Password password) { return PasswordHash.of("hash of " + password.value()); }
            @Override public boolean matches(String typed, PasswordHash hash) {
                checkedHashes.add(hash);
                return hash.value().equals("hash of " + typed);
            }
        };
        RefreshSecretPort secretPort = new RefreshSecretPort() {
            @Override public String newSecret() { return "generated-secret-" + ++secrets; }
            @Override public TokenFingerprint fingerprintOf(String secret) { return TokenFingerprint.of("f:" + secret); }
        };
        registration = new RegistrationService(userPort, hasher, clock);
        service = new SessionService(userPort, sessionPort, hasher,
                (userId, at) -> new AccessToken("access for " + userId, at.plus(Duration.ofMinutes(10))),
                secretPort, clock, Duration.ofDays(7));
        registration.register(ALICE, name("Alice"), Password.of(PASSWORD));
    }

    @Test
    @DisplayName("stores the hash of the password, never the password")
    void storesOnlyTheHash() {
        assertEquals(PasswordHash.of("hash of " + PASSWORD), users.values().iterator().next().getPasswordHash());
    }

    @Test
    @DisplayName("rejects a second account with the same e-mail address")
    @SpecificationRef(value = "US-13.AC-2", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void rejectsATakenEmail() {
        assertThrows(EmailAlreadyRegisteredException.class, () -> registration.register(
                EmailAddress.of("ALICE@example.com"), name("Other"), Password.of("another password")));
        assertEquals(1, users.size());
    }

    @Test
    @DisplayName("signs in with the right password and stores only the token's fingerprint")
    @SpecificationRef(value = "US-13.AC-4", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void signsIn() {
        SignedIn result = service.signIn(ALICE, PASSWORD);

        assertEquals("access for " + result.user().getId(), result.accessToken().value());
        assertEquals(now.plus(Duration.ofDays(7)), result.sessionExpiresAt());
        assertEquals(TokenFingerprint.of("f:" + result.refreshToken().secret()),
                sessions.get(result.refreshToken().sessionId()).getCurrent());
    }

    @Test
    @DisplayName("gives the same answer to a wrong password and to an unknown e-mail address")
    @SpecificationRef(value = "US-13.AC-5", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void wrongCredentialsLookTheSame() {
        String wrongPassword = assertThrows(InvalidCredentialsException.class,
                () -> service.signIn(ALICE, "not the password")).getMessage();
        String unknownUser = assertThrows(InvalidCredentialsException.class,
                () -> service.signIn(EmailAddress.of("bob@example.com"), PASSWORD)).getMessage();

        assertEquals(wrongPassword, unknownUser);
        assertEquals(2, checkedHashes.size(), "An unknown address must cost a password check too");
        assertTrue(sessions.isEmpty());
    }

    @Test
    @DisplayName("renews the access token and replaces the refresh token")
    @SpecificationRef(value = "US-13.AC-6", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void renews() {
        SignedIn first = service.signIn(ALICE, PASSWORD);
        now = now.plus(Duration.ofMinutes(10));

        SignedIn second = service.refresh(first.refreshToken());

        assertNotEquals(first.refreshToken().secret(), second.refreshToken().secret());
        assertEquals(first.refreshToken().sessionId(), second.refreshToken().sessionId());
        assertEquals(now.plus(Duration.ofMinutes(10)), second.accessToken().expiresAt());
        assertEquals(first.sessionExpiresAt(), second.sessionExpiresAt());
    }

    @Test
    @DisplayName("ends the session for everybody when an old refresh token comes back")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void anOldTokenEndsTheSession() {
        SignedIn first = service.signIn(ALICE, PASSWORD);
        SignedIn second = service.refresh(first.refreshToken());
        now = now.plus(Session.RETRY_WINDOW);

        assertThrows(SessionEndedException.class, () -> service.refresh(first.refreshToken()));
        assertThrows(SessionEndedException.class, () -> service.refresh(second.refreshToken()));
        assertTrue(sessions.isEmpty());
    }

    @Test
    @DisplayName("lets a reloaded page send the replaced token again for a moment")
    void aReloadedPageStaysSignedIn() {
        SignedIn first = service.signIn(ALICE, PASSWORD);
        service.refresh(first.refreshToken()); // the browser never received this answer
        now = now.plusSeconds(1);

        SignedIn retried = service.refresh(first.refreshToken());

        now = now.plus(Duration.ofHours(1));
        service.refresh(retried.refreshToken());
        assertEquals(1, sessions.size());
    }

    @Test
    @DisplayName("ends an expired session")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void anExpiredSessionEnds() {
        SignedIn signedIn = service.signIn(ALICE, PASSWORD);
        now = signedIn.sessionExpiresAt();

        assertThrows(SessionEndedException.class, () -> service.refresh(signedIn.refreshToken()));
        assertTrue(sessions.isEmpty());
    }

    @Test
    @DisplayName("signs out one browser and leaves the others alone")
    @SpecificationRef(value = "US-13.AC-8", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void signsOutOneBrowser() {
        SignedIn laptop = service.signIn(ALICE, PASSWORD);
        SignedIn phone = service.signIn(ALICE, PASSWORD);

        service.signOut(laptop.refreshToken());
        service.signOut(laptop.refreshToken()); // twice is not an error

        assertThrows(SessionEndedException.class, () -> service.refresh(laptop.refreshToken()));
        service.refresh(phone.refreshToken());
    }

    @Test
    @DisplayName("knows nothing about a session that never existed")
    @SpecificationRef(value = "US-13.AC-7", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void anUnknownSession() {
        assertThrows(SessionEndedException.class,
                () -> service.refresh(new RefreshToken(SessionId.of("made-up"), "secret")));
    }

    /** Written in full because {@code @DisplayName} of JUnit has the same short name. */
    private static io.github.alfredorueda.hexastock.identity.domain.DisplayName name(String value) {
        return io.github.alfredorueda.hexastock.identity.domain.DisplayName.of(value);
    }
}
