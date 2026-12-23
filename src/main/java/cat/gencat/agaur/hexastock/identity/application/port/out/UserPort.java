package cat.gencat.agaur.hexastock.identity.application.port.out;

import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.User;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

import java.util.Optional;

/** Secondary port: storing users. */
public interface UserPort {

    Optional<User> findById(UserId id);

    Optional<User> findByEmail(EmailAddress email);

    /**
     * Stores a new user. The store itself guarantees that an e-mail address is used once,
     * even when two people register it at the same moment.
     *
     * @throws cat.gencat.agaur.hexastock.identity.application.exception.EmailAlreadyRegisteredException
     *         if the e-mail address is taken
     */
    void createUser(User user);
}
