package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** A session as a document. It holds fingerprints of tokens, never a token. MongoDB deletes it after it expires. */
@Document(collection = "sessions")
public record SessionDocument(
        @Id String id,
        String userId,
        @Indexed(expireAfter = "0s") Instant expiresAt,
        String currentToken,
        String replacedToken,
        Instant replacedAt) {
}
