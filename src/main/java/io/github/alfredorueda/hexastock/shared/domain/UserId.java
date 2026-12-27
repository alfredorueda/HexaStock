package io.github.alfredorueda.hexastock.shared.domain;

import java.util.Objects;
import java.util.UUID;

/**
 * UserId is a Value Object: the unique identifier of a person who uses HexaStock.
 *
 * <p>It lives in the shared kernel because two features need it and neither should
 * know the other. {@code identity} gives every user an id; {@code portfolio} only
 * remembers which id owns a portfolio. No name, e-mail or password is ever shared.</p>
 */
public record UserId(String value) {

    public UserId {
        Objects.requireNonNull(value, "UserId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("UserId value must not be blank");
        }
    }

    public static UserId generate() {
        return new UserId(UUID.randomUUID().toString());
    }

    public static UserId of(String value) {
        return new UserId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
