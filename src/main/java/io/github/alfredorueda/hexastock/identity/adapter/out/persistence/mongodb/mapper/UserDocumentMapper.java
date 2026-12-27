package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.mapper;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.document.UserDocument;
import io.github.alfredorueda.hexastock.identity.domain.DisplayName;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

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
