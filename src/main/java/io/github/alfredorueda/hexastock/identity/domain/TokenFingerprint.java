package io.github.alfredorueda.hexastock.identity.domain;

import java.util.Objects;

/** A one-way summary of a refresh token's secret: enough to recognize it, useless to rebuild it. */
public record TokenFingerprint(String value) {

    public TokenFingerprint {
        Objects.requireNonNull(value, "TokenFingerprint value must not be null");
    }

    public static TokenFingerprint of(String value) {
        return new TokenFingerprint(value);
    }
}
