package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.identity.domain.User;

/** What the API tells about a user. The password hash never leaves the server. */
public record UserDTO(String id, String email, String displayName) {

    public static UserDTO from(User user) {
        return new UserDTO(user.getId().value(), user.getEmail().value(), user.getDisplayName().value());
    }
}
