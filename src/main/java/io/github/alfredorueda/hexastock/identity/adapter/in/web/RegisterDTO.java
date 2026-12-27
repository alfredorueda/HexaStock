package io.github.alfredorueda.hexastock.identity.adapter.in.web;

/** Request to create an account. */
public record RegisterDTO(String email, String displayName, String password) {

    /** Hides the password, so the request can be logged safely. */
    @Override
    public String toString() {
        return "RegisterDTO[email=" + email + ", displayName=" + displayName + "]";
    }
}
