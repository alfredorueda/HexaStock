package io.github.alfredorueda.hexastock.identity.domain;

import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Session is an Aggregate Root: one browser where a user is signed in.
 *
 * <p>A refresh token works once. Each use replaces it, so the session always knows the
 * only good one. If an older token comes back, somebody has a copy: the session cannot
 * tell the thief from the owner, so it accepts neither and the application ends it.</p>
 *
 * <p>There is one honest exception. A page reloaded while its answer is still traveling
 * never receives the new token and sends the old one again. The token that was replaced
 * last is therefore still accepted for {@link #RETRY_WINDOW}.</p>
 *
 * <p>A session ends at a fixed moment after signing in, however much it is used.</p>
 */
public class Session {

    /** How long the token that was just replaced is still accepted. */
    public static final Duration RETRY_WINDOW = Duration.ofSeconds(10);

    private final SessionId id;
    private final UserId userId;
    private final Instant expiresAt;
    private TokenFingerprint current;
    private TokenFingerprint replaced;
    private Instant replacedAt;

    /** Rebuilds a stored session. {@code replaced} and {@code replacedAt} are null until the first renewal. */
    public Session(SessionId id, UserId userId, Instant expiresAt,
                   TokenFingerprint current, TokenFingerprint replaced, Instant replacedAt) {
        this.id = Objects.requireNonNull(id, "Session id must not be null");
        this.userId = Objects.requireNonNull(userId, "User id must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "Expiry must not be null");
        this.current = Objects.requireNonNull(current, "Current token must not be null");
        if ((replaced == null) != (replacedAt == null)) {
            throw new IllegalArgumentException("A replaced token needs the moment it was replaced");
        }
        this.replaced = replaced;
        this.replacedAt = replacedAt;
    }

    public static Session start(UserId userId, TokenFingerprint token, Instant now, Duration lifetime) {
        return new Session(SessionId.generate(), userId, now.plus(lifetime), token, null, null);
    }

    /** Whether a browser that sends this token may continue the session. */
    public boolean accepts(TokenFingerprint token, Instant now) {
        return now.isBefore(expiresAt) && (token.equals(current) || isRetry(token, now));
    }

    /**
     * Swaps the token that the browser sent for a new one.
     *
     * @throws IllegalStateException if the session does not accept {@code sent}
     */
    public void replaceToken(TokenFingerprint sent, TokenFingerprint next, Instant now) {
        if (!accepts(sent, now)) {
            throw new IllegalStateException("The session does not accept this token");
        }
        if (sent.equals(current)) {
            replaced = current;
            replacedAt = now;
        }
        // On a retry, "replaced" stays as it is, so its window never grows.
        current = next;
    }

    private boolean isRetry(TokenFingerprint token, Instant now) {
        return token.equals(replaced) && now.isBefore(replacedAt.plus(RETRY_WINDOW));
    }

    public SessionId getId() {
        return id;
    }

    public UserId getUserId() {
        return userId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public TokenFingerprint getCurrent() {
        return current;
    }

    public Optional<TokenFingerprint> getReplaced() {
        return Optional.ofNullable(replaced);
    }

    public Optional<Instant> getReplacedAt() {
        return Optional.ofNullable(replacedAt);
    }
}
