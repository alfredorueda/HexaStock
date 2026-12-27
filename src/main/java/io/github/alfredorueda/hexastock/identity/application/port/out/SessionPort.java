package io.github.alfredorueda.hexastock.identity.application.port.out;

import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;

import java.util.Optional;

/**
 * Secondary port: storing the sessions.
 *
 * <p>Signing out deletes a session. One that simply expires cannot be used, and each store
 * may delete it when it likes: MongoDB does so by itself, and with MySQL the tables last as
 * long as the application.</p>
 */
public interface SessionPort {

    /** Loads a session to change it: two requests cannot both replace the same token. */
    Optional<Session> findById(SessionId id);

    void saveSession(Session session);

    /** Removes a session. Does nothing if it is not there. */
    void deleteSession(SessionId id);
}
