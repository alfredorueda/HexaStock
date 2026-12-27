package io.github.alfredorueda.hexastock.identity.domain;

import java.time.Instant;
import java.util.Objects;

/** The short-lived token that a browser sends with every API request. */
public record AccessToken(String value, Instant expiresAt) {

    public AccessToken {
        Objects.requireNonNull(value, "Access token value must not be null");
        Objects.requireNonNull(expiresAt, "Expiry must not be null");
    }

    @Override
    public String toString() {
        return "[hidden]";
    }
}
