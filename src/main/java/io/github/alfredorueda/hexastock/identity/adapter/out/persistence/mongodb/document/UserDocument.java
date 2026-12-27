package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** A user as a document. The unique index is what keeps an e-mail address to one account. */
@Document(collection = "users")
public record UserDocument(
        @Id String id,
        @Indexed(unique = true) String email,
        String displayName,
        String passwordHash,
        Instant registeredAt) {
}
