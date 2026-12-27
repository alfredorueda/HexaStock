package io.github.alfredorueda.hexastock.identity.adapter.in.web;

import io.github.alfredorueda.hexastock.identity.application.port.in.SignedIn;

import java.time.Instant;

/**
 * Answer to signing in and to continuing a session.
 *
 * <p>The refresh token is missing on purpose: it travels only in an HttpOnly cookie,
 * where no script can read it.</p>
 *
 * @param accessToken          goes in the {@code Authorization: Bearer} header of every request
 * @param accessTokenExpiresAt when to ask for another access token
 * @param sessionExpiresAt     when the user will have to sign in again
 * @param user                 who is signed in
 */
public record SignedInDTO(String accessToken, Instant accessTokenExpiresAt, Instant sessionExpiresAt, UserDTO user) {

    public static SignedInDTO from(SignedIn signedIn) {
        return new SignedInDTO(
                signedIn.accessToken().value(),
                signedIn.accessToken().expiresAt(),
                signedIn.sessionExpiresAt(),
                UserDTO.from(signedIn.user()));
    }

    /** Hides the token, so the answer can be logged safely. */
    @Override
    public String toString() {
        return "SignedInDTO[user=" + user + "]";
    }
}
