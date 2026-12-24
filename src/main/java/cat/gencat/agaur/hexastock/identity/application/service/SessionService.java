package cat.gencat.agaur.hexastock.identity.application.service;

import cat.gencat.agaur.hexastock.identity.application.exception.InvalidCredentialsException;
import cat.gencat.agaur.hexastock.identity.application.exception.SessionEndedException;
import cat.gencat.agaur.hexastock.identity.application.port.in.SessionUseCase;
import cat.gencat.agaur.hexastock.identity.application.port.in.SignedIn;
import cat.gencat.agaur.hexastock.identity.application.port.out.AccessTokenPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.PasswordHasherPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.RefreshSecretPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.SessionPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.UserPort;
import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.Password;
import cat.gencat.agaur.hexastock.identity.domain.PasswordHash;
import cat.gencat.agaur.hexastock.identity.domain.RefreshToken;
import cat.gencat.agaur.hexastock.identity.domain.Session;
import cat.gencat.agaur.hexastock.identity.domain.TokenFingerprint;
import cat.gencat.agaur.hexastock.identity.domain.User;
import cat.gencat.agaur.hexastock.shared.application.RetryOnWriteConflict;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Application service that opens, continues and closes sessions.
 *
 * <p>{@code dontRollbackOn} matters. When an old refresh token comes back, the session
 * is deleted <em>and</em> the request fails. A normal rollback would undo the deletion,
 * and the copied token would keep working.</p>
 */
@Transactional(dontRollbackOn = SessionEndedException.class)
public class SessionService implements SessionUseCase {

    private final UserPort userPort;
    private final SessionPort sessionPort;
    private final PasswordHasherPort passwordHasherPort;
    private final AccessTokenPort accessTokenPort;
    private final RefreshSecretPort refreshSecretPort;
    private final Clock clock;
    private final Duration sessionLifetime;
    private final PasswordHash decoy;

    public SessionService(UserPort userPort, SessionPort sessionPort, PasswordHasherPort passwordHasherPort,
                          AccessTokenPort accessTokenPort, RefreshSecretPort refreshSecretPort,
                          Clock clock, Duration sessionLifetime) {
        this.userPort = userPort;
        this.sessionPort = sessionPort;
        this.passwordHasherPort = passwordHasherPort;
        this.accessTokenPort = accessTokenPort;
        this.refreshSecretPort = refreshSecretPort;
        this.clock = clock;
        this.sessionLifetime = sessionLifetime;
        this.decoy = passwordHasherPort.hash(Password.of(refreshSecretPort.newSecret()));
    }

    @Override
    public SignedIn signIn(EmailAddress email, String password) {
        Optional<User> found = userPort.findByEmail(email);
        // An unknown address is checked against a decoy, so it takes as long as a wrong password.
        boolean matches = passwordHasherPort.matches(password, found.map(User::getPasswordHash).orElse(decoy));
        User user = found.filter(u -> matches).orElseThrow(InvalidCredentialsException::new);

        Instant now = clock.instant();
        String secret = refreshSecretPort.newSecret();
        Session session = Session.start(user.getId(), refreshSecretPort.fingerprintOf(secret), now, sessionLifetime);
        sessionPort.saveSession(session);
        return signedIn(user, session, secret, now);
    }

    @Override
    @RetryOnWriteConflict
    public SignedIn refresh(RefreshToken refreshToken) {
        Instant now = clock.instant();
        Session session = sessionPort.findById(refreshToken.sessionId()).orElseThrow(SessionEndedException::new);
        TokenFingerprint sent = refreshSecretPort.fingerprintOf(refreshToken.secret());
        if (!session.accepts(sent, now)) {
            sessionPort.deleteSession(session.getId());
            throw new SessionEndedException();
        }
        User user = userPort.findById(session.getUserId()).orElseThrow(SessionEndedException::new);

        String secret = refreshSecretPort.newSecret();
        session.replaceToken(sent, refreshSecretPort.fingerprintOf(secret), now);
        sessionPort.saveSession(session);
        return signedIn(user, session, secret, now);
    }

    @Override
    @RetryOnWriteConflict
    public void signOut(RefreshToken refreshToken) {
        sessionPort.deleteSession(refreshToken.sessionId());
    }

    private SignedIn signedIn(User user, Session session, String secret, Instant now) {
        return new SignedIn(user, accessTokenPort.issueFor(user.getId(), now),
                new RefreshToken(session.getId(), secret), session.getExpiresAt());
    }
}
