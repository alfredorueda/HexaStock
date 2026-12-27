package io.github.alfredorueda.hexastock.identity.domain;

import java.util.Objects;

/** What HexaStock stores instead of a password. The password cannot be read back from it. */
public record PasswordHash(String value) {

    public PasswordHash {
        Objects.requireNonNull(value, "PasswordHash value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("PasswordHash value must not be blank");
        }
    }

    public static PasswordHash of(String value) {
        return new PasswordHash(value);
    }

    @Override
    public String toString() {
        return "[hidden]";
    }
}
