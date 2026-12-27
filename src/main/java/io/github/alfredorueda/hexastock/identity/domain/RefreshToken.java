package io.github.alfredorueda.hexastock.identity.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * The long-lived token that lets one browser ask for new access tokens.
 *
 * <p>It names a session and carries a random secret: {@code <session id>.<secret>}.
 * HexaStock stores only the {@link TokenFingerprint} of the secret, so a copy of the
 * database is not enough to sign in as anybody.</p>
 */
public record RefreshToken(SessionId sessionId, String secret) {

    public RefreshToken {
        Objects.requireNonNull(sessionId, "Session id must not be null");
        Objects.requireNonNull(secret, "Secret must not be null");
    }

    /** Reads a token sent by a browser. Text that is not a token gives an empty result. */
    public static Optional<RefreshToken> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        int dot = text.indexOf('.');
        if (dot <= 0 || dot == text.length() - 1 || text.substring(0, dot).isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new RefreshToken(SessionId.of(text.substring(0, dot)), text.substring(dot + 1)));
    }

    /** The text that the browser keeps. Write it to the cookie and nowhere else. */
    public String asText() {
        return sessionId.value() + "." + secret;
    }

    @Override
    public String toString() {
        return "[hidden]";
    }
}
