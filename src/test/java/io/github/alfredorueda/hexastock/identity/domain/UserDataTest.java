package io.github.alfredorueda.hexastock.identity.domain;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("fast")
@DisplayName("What a user types: e-mail, name, password and token")
class UserDataTest {

    @Test
    @DisplayName("an e-mail address is the same in capitals and with spaces around it")
    void emailIsNormalized() {
        assertEquals(EmailAddress.of("alice@example.com"), EmailAddress.of("  Alice@Example.COM "));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"alice", "alice@", "@example.com", "alice@example", "a b@example.com",
            "alice@example..com", "alice@@example.com"})
    @DisplayName("text that is not an e-mail address is rejected")
    @SpecificationRef(value = "US-13.AC-3", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void badEmailIsRejected(String text) {
        assertThrows(InvalidUserDataException.class, () -> EmailAddress.of(text));
    }

    @Test
    @DisplayName("an e-mail address has at most 254 characters")
    void emailLength() {
        String longest = "x".repeat(242) + "@example.com";
        assertEquals(longest, EmailAddress.of(longest).value());
        assertThrows(InvalidUserDataException.class, () -> EmailAddress.of("x" + longest));
    }

    @Test
    @DisplayName("a password needs 10 characters and fits in 72 bytes")
    @SpecificationRef(value = "US-13.AC-3", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void passwordLength() {
        assertThrows(InvalidUserDataException.class, () -> Password.of(null));
        assertThrows(InvalidUserDataException.class, () -> Password.of("x".repeat(9)));
        assertEquals("x".repeat(10), Password.of("x".repeat(10)).value());
        assertEquals("x".repeat(72), Password.of("x".repeat(72)).value());
        assertThrows(InvalidUserDataException.class, () -> Password.of("x".repeat(73)));
        assertThrows(InvalidUserDataException.class, () -> Password.of("é".repeat(37)));
    }

    @Test
    @DisplayName("a name is trimmed and may not be empty or longer than 60 characters")
    @SpecificationRef(value = "US-13.AC-3", level = TestLevel.DOMAIN, feature = "register-and-sign-in.feature")
    void displayName() {
        assertEquals("Alice", name(" Alice ").value());
        assertEquals("x".repeat(60), name("x".repeat(60)).value());
        assertThrows(InvalidUserDataException.class, () -> name("  "));
        assertThrows(InvalidUserDataException.class, () -> name("x".repeat(61)));
    }

    @Test
    @DisplayName("a refresh token survives the trip through a cookie")
    void refreshTokenRoundTrip() {
        RefreshToken token = new RefreshToken(SessionId.of("s-1"), "secret.with-a.dot");

        assertEquals(token, RefreshToken.parse(token.asText()).orElseThrow());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"no-dot", ".secret", "session.", " .secret"})
    @DisplayName("text that is not a refresh token is no token at all")
    void badRefreshToken(String text) {
        assertTrue(RefreshToken.parse(text).isEmpty());
    }

    @Test
    @DisplayName("secrets do not show up when an object is printed")
    void secretsAreHidden() {
        String secret = "correct horse battery";
        for (Object holder : new Object[] {
                Password.of(secret),
                PasswordHash.of(secret),
                new RefreshToken(SessionId.of("s-1"), secret),
                new AccessToken(secret, Instant.EPOCH)}) {
            assertFalse(holder.toString().contains(secret), holder.getClass().getSimpleName());
        }
    }

    /** Written in full because {@code @DisplayName} of JUnit has the same short name. */
    private static io.github.alfredorueda.hexastock.identity.domain.DisplayName name(String value) {
        return io.github.alfredorueda.hexastock.identity.domain.DisplayName.of(value);
    }
}
