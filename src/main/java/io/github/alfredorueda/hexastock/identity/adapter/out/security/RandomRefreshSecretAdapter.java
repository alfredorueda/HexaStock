package io.github.alfredorueda.hexastock.identity.adapter.out.security;

import io.github.alfredorueda.hexastock.identity.application.port.out.RefreshSecretPort;
import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Creates refresh-token secrets of 256 random bits with Spring Security's generator.
 *
 * <p>The fingerprint is a plain SHA-256. A slow password hash would add nothing here:
 * it protects words that people choose, and nobody can guess 256 random bits.</p>
 */
@Component
public class RandomRefreshSecretAdapter implements RefreshSecretPort {

    private static final int SECRET_BYTES = 32;

    private final StringKeyGenerator generator =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), SECRET_BYTES);

    @Override
    public String newSecret() {
        return generator.generateKey();
    }

    @Override
    public TokenFingerprint fingerprintOf(String secret) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            return TokenFingerprint.of(HexFormat.of().formatHex(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform must offer SHA-256", e);
        }
    }
}
