package io.github.alfredorueda.hexastock.identity.application.exception;

/** Thrown when somebody registers with an e-mail address that already has an account. */
public class EmailAlreadyRegisteredException extends RuntimeException {
    public EmailAlreadyRegisteredException() {
        super("There is already an account with this e-mail address");
    }
}
