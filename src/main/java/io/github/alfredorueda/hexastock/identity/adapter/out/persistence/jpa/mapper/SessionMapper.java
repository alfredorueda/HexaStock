package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.mapper;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity.SessionJpaEntity;
import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;
import io.github.alfredorueda.hexastock.identity.domain.TokenFingerprint;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

public final class SessionMapper {

    private SessionMapper() {
        // Utility class - prevent instantiation
    }

    public static Session toModelEntity(SessionJpaEntity entity) {
        return new Session(
                SessionId.of(entity.getId()),
                UserId.of(entity.getUserId()),
                entity.getExpiresAt(),
                TokenFingerprint.of(entity.getCurrentToken()),
                entity.getReplacedToken() == null ? null : TokenFingerprint.of(entity.getReplacedToken()),
                entity.getReplacedAt());
    }

    public static SessionJpaEntity toJpaEntity(Session session) {
        return new SessionJpaEntity(
                session.getId().value(),
                session.getUserId().value(),
                session.getExpiresAt(),
                session.getCurrent().value(),
                session.getReplaced().map(TokenFingerprint::value).orElse(null),
                session.getReplacedAt().orElse(null));
    }
}
