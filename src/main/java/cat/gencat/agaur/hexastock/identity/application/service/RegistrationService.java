package cat.gencat.agaur.hexastock.identity.application.service;

import cat.gencat.agaur.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import cat.gencat.agaur.hexastock.identity.application.port.in.RegistrationUseCase;
import cat.gencat.agaur.hexastock.identity.application.port.out.PasswordHasherPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.UserPort;
import cat.gencat.agaur.hexastock.identity.domain.DisplayName;
import cat.gencat.agaur.hexastock.identity.domain.EmailAddress;
import cat.gencat.agaur.hexastock.identity.domain.Password;
import cat.gencat.agaur.hexastock.identity.domain.User;
import cat.gencat.agaur.hexastock.shared.application.RetryOnWriteConflict;
import jakarta.transaction.Transactional;

import java.time.Clock;

/** Application service that creates accounts. */
@Transactional
public class RegistrationService implements RegistrationUseCase {

    private final UserPort userPort;
    private final PasswordHasherPort passwordHasherPort;
    private final Clock clock;

    public RegistrationService(UserPort userPort, PasswordHasherPort passwordHasherPort, Clock clock) {
        this.userPort = userPort;
        this.passwordHasherPort = passwordHasherPort;
        this.clock = clock;
    }

    @Override
    @RetryOnWriteConflict
    public User register(EmailAddress email, DisplayName displayName, Password password) {
        if (userPort.findByEmail(email).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }
        User user = User.register(email, displayName, passwordHasherPort.hash(password), clock.instant());
        userPort.createUser(user);
        return user;
    }
}
