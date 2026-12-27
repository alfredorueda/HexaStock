package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Collate;

import java.time.Instant;

/** A user as a row. The unique column is what keeps an e-mail address to one account. */
@Entity
@Table(name = "app_user")
public class UserJpaEntity {

    @Id
    private String id;

    /** Compared letter by letter. By default MySQL would take "jose" and "josé" for the same address. */
    @Collate("utf8mb4_bin")
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private Instant registeredAt;

    protected UserJpaEntity() {
    }

    public UserJpaEntity(String id, String email, String displayName, String passwordHash, Instant registeredAt) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.registeredAt = registeredAt;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
