package cat.gencat.agaur.hexastock.identity.application.port.out;

import cat.gencat.agaur.hexastock.identity.domain.TokenFingerprint;

/** Secondary port: creating the random secret of a refresh token and recognising it later. */
public interface RefreshSecretPort {

    /** A new secret that nobody can guess. */
    String newSecret();

    TokenFingerprint fingerprintOf(String secret);
}
