package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** A session as a row. It holds fingerprints of tokens, never a token. */
@Entity
@Table(name = "user_session")
public class SessionJpaEntity {

    @Id
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private String currentToken;

    private String replacedToken;

    private Instant replacedAt;

    protected SessionJpaEntity() {
    }

    public SessionJpaEntity(String id, String userId, Instant expiresAt,
                            String currentToken, String replacedToken, Instant replacedAt) {
        this.id = id;
        this.userId = userId;
        this.expiresAt = expiresAt;
        this.currentToken = currentToken;
        this.replacedToken = replacedToken;
        this.replacedAt = replacedAt;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public String getCurrentToken() {
        return currentToken;
    }

    public String getReplacedToken() {
        return replacedToken;
    }

    public Instant getReplacedAt() {
        return replacedAt;
    }
}
