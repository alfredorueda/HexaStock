package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.mapper;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.entity.UserJpaEntity;
import cat.gencat.agaur.hexastock.identity.domain.DisplayName;
import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.PasswordHash;
import cat.gencat.agaur.hexastock.identity.domain.User;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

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
