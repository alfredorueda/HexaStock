package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** A session as a document. It holds fingerprints of tokens, never a token. */
@Document(collection = "sessions")
public record SessionDocument(
        @Id String id,
        String userId,
        Instant expiresAt,
        String currentToken,
        String replacedToken,
        Instant replacedAt) {
}
