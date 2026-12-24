package cat.gencat.agaur.hexastock.identity.application.port.in;

import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.RefreshToken;

/** Primary port: signing in, staying signed in and signing out. */
public interface SessionUseCase {

    /**
     * Starts a session.
     *
     * @throws cat.gencat.agaur.hexastock.identity.application.exception.InvalidCredentialsException
     *         if the e-mail address or the password is wrong
     */
    SignedIn signIn(EmailAddress email, String password);

    /**
     * Continues a session: gives a new access token and replaces the refresh token.
     *
     * @throws cat.gencat.agaur.hexastock.identity.application.exception.SessionEndedException
     *         if the session has expired or does not accept the token; the session is then closed
     */
    SignedIn refresh(RefreshToken refreshToken);

    /** Closes a session. Closing one that no longer exists is not an error. */
    void signOut(RefreshToken refreshToken);
}
