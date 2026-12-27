package io.github.alfredorueda.hexastock.identity.application.port.out;

import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;

/** Secondary port: creating the random secret of a refresh token and recognizing it later. */
public interface RefreshSecretPort {

    /** A new secret that nobody can guess. */
    String newSecret();

    TokenFingerprint fingerprintOf(String secret);
}
