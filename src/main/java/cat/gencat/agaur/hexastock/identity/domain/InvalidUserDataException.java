package cat.gencat.agaur.hexastock.identity.domain;

import cat.gencat.agaur.hexastock.shared.domain.DomainException;

/** Thrown when an e-mail address, a name or a new password breaks its rule. The message says how to fix it. */
public class InvalidUserDataException extends DomainException {
    public InvalidUserDataException(String message) {
        super(message);
    }
}
