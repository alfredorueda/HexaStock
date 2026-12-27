package io.github.alfredorueda.hexastock.identity.adapter.out.security;

import io.github.alfredorueda.hexastock.identity.application.port.out.AccessTokenPort;
import io.github.alfredorueda.hexastock.identity.domain.AccessToken;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Issues access tokens as signed JSON Web Tokens, with Spring Security's own encoder.
 *
 * <p>Anybody who holds a JWT can read it, so it says only what the API needs: who issued
 * it, for which user id and until when. It carries no name and no e-mail address.</p>
 */
@Component
public class JwtAccessTokenAdapter implements AccessTokenPort {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Duration lifetime;

    public JwtAccessTokenAdapter(JwtEncoder jwtEncoder,
                                 @Value("${hexastock.security.issuer}") String issuer,
                                 @Value("${hexastock.security.access-token-lifetime}") Duration lifetime) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.lifetime = lifetime;
    }

    @Override
    public AccessToken issueFor(UserId userId, Instant now) {
        Instant expiresAt = now.plus(lifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(userId.value())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, expiresAt);
    }
}
