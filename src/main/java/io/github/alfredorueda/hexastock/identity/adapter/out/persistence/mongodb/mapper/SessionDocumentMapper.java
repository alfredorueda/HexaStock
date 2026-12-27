package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.mapper;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.document.SessionDocument;
import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;
import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

public final class SessionDocumentMapper {

    private SessionDocumentMapper() {
        // Utility class - prevent instantiation
    }

    public static Session toModelEntity(SessionDocument document) {
        return new Session(
                SessionId.of(document.id()),
                UserId.of(document.userId()),
                document.expiresAt(),
                TokenFingerprint.of(document.currentToken()),
                document.replacedToken() == null ? null : TokenFingerprint.of(document.replacedToken()),
                document.replacedAt());
    }

    public static SessionDocument toDocument(Session session) {
        return new SessionDocument(
                session.getId().value(),
                session.getUserId().value(),
                session.getExpiresAt(),
                session.getCurrent().value(),
                session.getReplaced().map(TokenFingerprint::value).orElse(null),
                session.getReplacedAt().orElse(null));
    }
}
