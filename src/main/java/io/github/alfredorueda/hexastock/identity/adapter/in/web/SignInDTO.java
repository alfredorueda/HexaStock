package io.github.alfredorueda.hexastock.identity.adapter.in.web;

/** Request to sign in. */
public record SignInDTO(String email, String password) {

    /** Hides the password, so the request can be logged safely. */
    @Override
    public String toString() {
        return "SignInDTO[email=" + email + "]";
    }
}
