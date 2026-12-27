package io.github.alfredorueda.hexastock.identity.domain;

import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.time.Instant;
import java.util.Objects;

/**
 * User is an Aggregate Root: a person with an account.
 *
 * <p>It knows nothing about portfolios. A portfolio remembers the id of its owner,
 * so the two aggregates meet only through {@link UserId}.</p>
 */
public class User {

    private final UserId id;
    private final EmailAddress email;
    private final DisplayName displayName;
    private final PasswordHash passwordHash;
    private final Instant registeredAt;

    public User(UserId id, EmailAddress email, DisplayName displayName, PasswordHash passwordHash, Instant registeredAt) {
        this.id = Objects.requireNonNull(id, "User id must not be null");
        this.email = Objects.requireNonNull(email, "E-mail must not be null");
        this.displayName = Objects.requireNonNull(displayName, "Display name must not be null");
        this.passwordHash = Objects.requireNonNull(passwordHash, "Password hash must not be null");
        this.registeredAt = Objects.requireNonNull(registeredAt, "Registered at must not be null");
    }

    public static User register(EmailAddress email, DisplayName displayName, PasswordHash passwordHash, Instant now) {
        return new User(UserId.generate(), email, displayName, passwordHash, now);
    }

    public UserId getId() {
        return id;
    }

    public EmailAddress getEmail() {
        return email;
    }

    public DisplayName getDisplayName() {
        return displayName;
    }

    public PasswordHash getPasswordHash() {
        return passwordHash;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
