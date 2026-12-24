package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.mapper;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.document.UserDocument;
import cat.gencat.agaur.hexastock.identity.domain.DisplayName;
import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.PasswordHash;
import cat.gencat.agaur.hexastock.identity.domain.User;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

public final class UserDocumentMapper {

    private UserDocumentMapper() {
        // Utility class - prevent instantiation
    }

    public static User toModelEntity(UserDocument document) {
        return new User(
                UserId.of(document.id()),
                EmailAddress.of(document.email()),
                DisplayName.of(document.displayName()),
                PasswordHash.of(document.passwordHash()),
                document.registeredAt());
    }

    public static UserDocument toDocument(User user) {
        return new UserDocument(
                user.getId().value(),
                user.getEmail().value(),
                user.getDisplayName().value(),
                user.getPasswordHash().value(),
                user.getRegisteredAt());
    }
}
