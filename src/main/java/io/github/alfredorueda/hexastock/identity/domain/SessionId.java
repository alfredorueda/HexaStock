package io.github.alfredorueda.hexastock.identity.domain;

import java.util.Objects;
import java.util.UUID;

/** Unique identifier of a {@link Session}. */
public record SessionId(String value) {

    public SessionId {
        Objects.requireNonNull(value, "SessionId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("SessionId value must not be blank");
        }
    }

    public static SessionId generate() {
        return new SessionId(UUID.randomUUID().toString());
    }

    public static SessionId of(String value) {
        return new SessionId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
