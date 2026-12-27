package io.github.alfredorueda.hexastock.identity.application.exception;

/** Thrown when a browser asks to continue a session that has expired, was closed or never existed. */
public class SessionEndedException extends RuntimeException {
    public SessionEndedException() {
        super("Your session has ended. Sign in again to continue");
    }
}
