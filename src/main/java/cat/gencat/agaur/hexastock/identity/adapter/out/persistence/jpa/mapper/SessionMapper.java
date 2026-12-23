package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.mapper;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.entity.SessionJpaEntity;
import cat.gencat.agaur.hexastock.identity.domain.Session;
import cat.gencat.agaur.hexastock.identity.domain.SessionId;
import cat.gencat.agaur.hexastock.identity.domain.TokenFingerprint;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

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
