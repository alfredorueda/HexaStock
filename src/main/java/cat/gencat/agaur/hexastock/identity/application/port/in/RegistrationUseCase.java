package cat.gencat.agaur.hexastock.identity.application.port.in;

import cat.gencat.agaur.hexastock.identity.domain.DisplayName;
import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.Password;
import cat.gencat.agaur.hexastock.identity.domain.User;

/** Primary port: creating an account. */
public interface RegistrationUseCase {

    /**
     * Creates an account. It does not sign the user in.
     *
     * @throws cat.gencat.agaur.hexastock.identity.application.exception.EmailAlreadyRegisteredException
     *         if the e-mail address already has an account
     */
    User register(EmailAddress email, DisplayName displayName, Password password);
}
