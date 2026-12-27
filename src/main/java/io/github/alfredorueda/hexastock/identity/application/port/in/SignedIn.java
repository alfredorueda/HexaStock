package io.github.alfredorueda.hexastock.identity.application.port.in;

import io.github.alfredorueda.hexastock.identity.domain.AccessToken;
import io.github.alfredorueda.hexastock.identity.domain.RefreshToken;
import io.github.alfredorueda.hexastock.identity.domain.User;

import java.time.Instant;

/** What a browser receives when a session starts or continues. */
public record SignedIn(User user, AccessToken accessToken, RefreshToken refreshToken, Instant sessionExpiresAt) {
}
