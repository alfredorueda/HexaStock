package io.github.alfredorueda.hexastock.identity.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The e-mail address a user signs in with, always in lower case.
 *
 * <p>The check only catches typing mistakes. Whether the address exists and belongs
 * to the user can only be proved by sending a message to it, which HexaStock does not do.</p>
 */
public record EmailAddress(String value) {

    private static final int MAX_LENGTH = 254;
    // The last "++" keeps what it has read and never tries again with less.
    private static final Pattern SHAPE = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)++");

    public EmailAddress {
        value = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || !SHAPE.matcher(value).matches()) {
            throw new InvalidUserDataException("Enter an e-mail address such as name@example.com");
        }
    }

    public static EmailAddress of(String value) {
        return new EmailAddress(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
