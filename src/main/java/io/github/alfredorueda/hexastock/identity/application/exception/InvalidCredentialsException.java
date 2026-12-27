package io.github.alfredorueda.hexastock.identity.application.exception;

/**
 * Thrown when signing in fails.
 *
 * <p>The message is the same for an unknown e-mail address and for a wrong password,
 * so it does not tell a stranger who has an account. Registering does tell: a taken address
 * answers 409. Hiding that would need a confirmation by e-mail.</p>
 */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("The e-mail address or the password is not correct");
    }
}
