package io.github.alfredorueda.hexastock.identity.application.port.in;

import io.github.alfredorueda.hexastock.identity.domain.DisplayName;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.Password;
import io.github.alfredorueda.hexastock.identity.domain.User;

/** Primary port: creating an account. */
public interface RegistrationUseCase {

    /**
     * Creates an account. It does not sign the user in.
     *
     * @throws io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException
     *         if the e-mail address already has an account
     */
    User register(EmailAddress email, DisplayName displayName, Password password);
}
