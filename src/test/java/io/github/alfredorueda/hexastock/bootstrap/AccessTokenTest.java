package io.github.alfredorueda.hexastock.bootstrap;

import io.github.alfredorueda.hexastock.identity.adapter.out.security.JwtAccessTokenAdapter;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Signs tokens with the real adapter and reads them with the decoder that guards the API. */
@Tag("fast")
@DisplayName("Access tokens")
class AccessTokenTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private final SecurityConfig config = new SecurityConfig();
    private final SecretKey key = config.signingKey(randomKey(48));
    private final JwtDecoder decoder = config.jwtDecoder(key, "hexastock");

    @Test
    @DisplayName("a token names its user, its issuer and its end, and nothing else")
    void aTokenSaysOnlyWhatIsNeeded() {
        Jwt jwt = decoder.decode(issue(key, "hexastock", Instant.now()));

        assertThat(jwt.getSubject()).isEqualTo("user-alice");
        assertThat(jwt.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    @DisplayName("an expired token is rejected")
    void expired() {
        assertRejected(issue(key, "hexastock", Instant.now().minus(Duration.ofHours(1))));
    }

    @Test
    @DisplayName("a token signed with another key is rejected")
    void anotherKey() {
        assertRejected(issue(config.signingKey(randomKey(48)), "hexastock", Instant.now()));
    }

    @Test
    @DisplayName("a token from another issuer is rejected")
    void anotherIssuer() {
        assertRejected(issue(key, "somebody-else", Instant.now()));
    }

    @Test
    @DisplayName("a token whose user was changed is rejected")
    void changedUser() {
        String[] parts = issue(key, "hexastock", Instant.now()).split("\\.");
        String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        parts[1] = base64Url(claims.replace("user-alice", "user-bob"));

        assertRejected(String.join(".", parts));
    }

    @Test
    @DisplayName("a token that says it needs no signature is rejected")
    void unsigned() {
        String claims = issue(key, "hexastock", Instant.now()).split("\\.")[1];

        assertRejected(base64Url("{\"alg\":\"none\"}") + "." + claims + ".");
    }

    @ParameterizedTest
    @ValueSource(strings = {"not Base64!", "c2hvcnQ="})
    @DisplayName("the application does not start with a broken or short signing key")
    void weakKeys(String value) {
        assertThatThrownBy(() -> config.signingKey(value))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("openssl rand -base64 48");
    }

    @Test
    @DisplayName("without a signing key, each run makes a new one")
    void noKey() {
        SecretKey first = config.signingKey("");
        SecretKey second = config.signingKey("");

        assertThat(first.getEncoded()).hasSizeGreaterThanOrEqualTo(32).isNotEqualTo(second.getEncoded());
        assertRejected(issue(first, "hexastock", Instant.now()));
    }

    private void assertRejected(String token) {
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    private String issue(SecretKey signingKey, String issuer, Instant now) {
        return new JwtAccessTokenAdapter(config.jwtEncoder(signingKey), issuer, Duration.ofMinutes(10))
                .issueFor(ALICE, now).value();
    }

    private static String base64Url(String text) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String randomKey(int bytes) {
        byte[] key = new byte[bytes];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
