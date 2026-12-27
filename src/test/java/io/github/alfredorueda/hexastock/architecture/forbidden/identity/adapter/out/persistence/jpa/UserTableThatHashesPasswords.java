package io.github.alfredorueda.hexastock.architecture.forbidden.identity.adapter.out.persistence.jpa;

import io.github.alfredorueda.hexastock.architecture.forbidden.identity.adapter.out.security.PasswordHasher;

/** FORBIDDEN (rule 6b): a persistence adapter must not use a security adapter. */
public class UserTableThatHashesPasswords {

    private PasswordHasher hasher;
}
