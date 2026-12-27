package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.identity.domain.RefreshToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * The cookie that carries the refresh token.
 *
 * <ul>
 *   <li>{@code HttpOnly}: scripts cannot read it, so injected code cannot steal it.</li>
 *   <li>{@code SameSite=Strict}: the browser never sends it on a request started by another site.</li>
 *   <li>{@code Path=/api/auth}: it does not travel with ordinary API requests.</li>
 *   <li>{@code Secure}: it travels only over HTTPS. Browsers disagree about
 *       {@code http://localhost}, so a local run may switch it off.</li>
 * </ul>
 */
@Component
class RefreshCookie {

    static final String NAME = "hexastock_refresh";
    static final String PATH = "/api/auth";

    private final boolean secure;

    RefreshCookie(@Value("${hexastock.security.secure-cookie}") boolean secure) {
        this.secure = secure;
    }

    String holding(RefreshToken token, Instant expiresAt) {
        Duration left = Duration.between(Instant.now(), expiresAt);
        return build(token.asText(), left.isNegative() ? Duration.ZERO : left);
    }

    /** Tells the browser to forget the cookie. */
    String cleared() {
        return build("", Duration.ZERO);
    }

    private String build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
