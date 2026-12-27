package io.github.alfredorueda.hexastock.identity.domain;

/** The name shown to the user. It identifies nobody: two users may share it. */
public record DisplayName(String value) {

    private static final int MAX_LENGTH = 60;

    public DisplayName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidUserDataException("Enter a name of 1 to " + MAX_LENGTH + " characters");
        }
    }

    public static DisplayName of(String value) {
        return new DisplayName(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
