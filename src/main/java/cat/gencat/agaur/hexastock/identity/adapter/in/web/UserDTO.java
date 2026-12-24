package cat.gencat.agaur.hexastock.identity.adapter.in.web;

import cat.gencat.agaur.hexastock.identity.domain.User;

/** What the API tells about a user. The password hash never leaves the server. */
public record UserDTO(String id, String email, String displayName) {

    public static UserDTO from(User user) {
        return new UserDTO(user.getId().value(), user.getEmail().value(), user.getDisplayName().value());
    }
}
