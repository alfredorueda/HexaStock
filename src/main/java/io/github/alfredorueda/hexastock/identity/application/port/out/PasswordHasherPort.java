package io.github.alfredorueda.hexastock.identity.application.port.out;

import io.github.alfredorueda.hexastock.identity.domain.Password;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;

/** Secondary port: turning passwords into hashes and checking them. */
public interface PasswordHasherPort {

    PasswordHash hash(Password password);

    /** @param typed the text somebody typed when signing in, which may not even be a valid password */
    boolean matches(String typed, PasswordHash hash);
}
