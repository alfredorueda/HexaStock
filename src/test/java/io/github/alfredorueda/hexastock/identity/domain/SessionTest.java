package io.github.alfredorueda.hexastock.identity.domain;

import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("fast")
@DisplayName("Session")
class SessionTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final Duration LIFETIME = Duration.ofDays(7);
    private static final TokenFingerprint FIRST = TokenFingerprint.of("first");
    private static final TokenFingerprint SECOND = TokenFingerprint.of("second");
    private static final TokenFingerprint THIRD = TokenFingerprint.of("third");

    private Session session;

    @BeforeEach
    void signIn() {
        session = Session.start(UserId.of("user-alice"), FIRST, NOW, LIFETIME);
    }

    @Test
    @DisplayName("accepts the token it was started with, and no other")
    void acceptsItsToken() {
        assertTrue(session.accepts(FIRST, NOW));
        assertFalse(session.accepts(SECOND, NOW));
    }

    @Test
    @DisplayName("accepts the new token after replacing the old one")
    void acceptsTheNewToken() {
        session.replaceToken(FIRST, SECOND, NOW);

        assertTrue(session.accepts(SECOND, NOW.plus(Duration.ofHours(1))));
    }

    @Test
    @DisplayName("accepts the replaced token for a moment, because a reloaded page never got the new one")
    void acceptsARetry() {
        session.replaceToken(FIRST, SECOND, NOW);

        assertTrue(session.accepts(FIRST, NOW.plus(Session.RETRY_WINDOW).minusMillis(1)));
        assertFalse(session.accepts(FIRST, NOW.plus(Session.RETRY_WINDOW)));
    }

    @Test
    @DisplayName("does not extend that moment when the old token is used again")
    void retriesDoNotExtendTheWindow() {
        session.replaceToken(FIRST, SECOND, NOW);
        session.replaceToken(FIRST, THIRD, NOW.plusSeconds(9));

        assertTrue(session.accepts(THIRD, NOW.plusSeconds(11)));
        assertFalse(session.accepts(FIRST, NOW.plusSeconds(11)));
        assertFalse(session.accepts(SECOND, NOW.plusSeconds(9)));
    }

    @Test
    @DisplayName("forgets a token as soon as two newer ones have replaced it")
    void forgetsOlderTokens() {
        session.replaceToken(FIRST, SECOND, NOW);
        session.replaceToken(SECOND, THIRD, NOW.plusSeconds(1));

        assertFalse(session.accepts(FIRST, NOW.plusSeconds(1)));
    }

    @Test
    @DisplayName("ends at a fixed moment, however much it is used")
    void endsAtAFixedMoment() {
        Instant justBefore = NOW.plus(LIFETIME).minusMillis(1);
        session.replaceToken(FIRST, SECOND, justBefore);

        assertTrue(session.accepts(SECOND, justBefore));
        assertFalse(session.accepts(SECOND, NOW.plus(LIFETIME)));
    }

    @Test
    @DisplayName("refuses to replace a token it does not accept")
    void refusesAnUnknownToken() {
        assertThrows(IllegalStateException.class, () -> session.replaceToken(SECOND, THIRD, NOW));
        assertTrue(session.accepts(FIRST, NOW));
    }
}
