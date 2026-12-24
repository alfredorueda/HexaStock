package cat.gencat.agaur.hexastock.identity.application.port.out;

import cat.gencat.agaur.hexastock.identity.domain.Session;
import cat.gencat.agaur.hexastock.identity.domain.SessionId;

import java.util.Optional;

/**
 * Secondary port: storing the sessions.
 *
 * <p>Signing out deletes a session. One that simply expires stays stored, where nobody can
 * use it; an application with real users would delete those from time to time.</p>
 */
public interface SessionPort {

    /** Loads a session to change it: two requests cannot both replace the same token. */
    Optional<Session> findById(SessionId id);

    void saveSession(Session session);

    /** Removes a session. Does nothing if it is not there. */
    void deleteSession(SessionId id);
}
