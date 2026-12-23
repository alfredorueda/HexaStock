package cat.gencat.agaur.hexastock.identity.application.port.in;

import cat.gencat.agaur.hexastock.identity.domain.AccessToken;
import cat.gencat.agaur.hexastock.identity.domain.RefreshToken;
import cat.gencat.agaur.hexastock.identity.domain.User;

import java.time.Instant;

/** What a browser receives when a session starts or continues. */
public record SignedIn(User user, AccessToken accessToken, RefreshToken refreshToken, Instant sessionExpiresAt) {
}
