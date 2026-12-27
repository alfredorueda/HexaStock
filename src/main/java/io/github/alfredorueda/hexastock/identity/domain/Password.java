package io.github.alfredorueda.hexastock.identity.domain;

import java.nio.charset.StandardCharsets;

/**
 * A password that a user chooses when registering.
 *
 * <p>Length is the only rule: it is what makes a password hard to guess, while
 * compulsory symbols mostly make it hard to remember. The upper limit is the number
 * of bytes that bcrypt reads.</p>
 *
 * <p>The value never leaves this object by accident: {@link #toString()} hides it, so
 * it cannot end up in a log. It is never stored, only its {@link PasswordHash}.</p>
 */
public record Password(String value) {

    public static final int MIN_CHARACTERS = 10;
    public static final int MAX_BYTES = 72;

    public Password {
        if (value == null || value.length() < MIN_CHARACTERS) {
            throw new InvalidUserDataException("Use a password of at least " + MIN_CHARACTERS + " characters");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new InvalidUserDataException("Use a shorter password: at most " + MAX_BYTES
                    + " letters or digits, and fewer with accents or emoji");
        }
    }

    public static Password of(String value) {
        return new Password(value);
    }

    @Override
    public String toString() {
        return "[hidden]";
    }
}
