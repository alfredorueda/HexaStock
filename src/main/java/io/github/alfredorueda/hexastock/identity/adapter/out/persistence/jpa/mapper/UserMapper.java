package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.mapper;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity.UserJpaEntity;
import io.github.alfredorueda.hexastock.identity.domain.DisplayName;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

public final class UserMapper {

    private UserMapper() {
        // Utility class - prevent instantiation
    }

    public static User toModelEntity(UserJpaEntity entity) {
        return new User(
                UserId.of(entity.getId()),
                EmailAddress.of(entity.getEmail()),
                DisplayName.of(entity.getDisplayName()),
                PasswordHash.of(entity.getPasswordHash()),
                entity.getRegisteredAt());
    }

    public static UserJpaEntity toJpaEntity(User user) {
        return new UserJpaEntity(
                user.getId().value(),
                user.getEmail().value(),
                user.getDisplayName().value(),
                user.getPasswordHash().value(),
                user.getRegisteredAt());
    }
}
