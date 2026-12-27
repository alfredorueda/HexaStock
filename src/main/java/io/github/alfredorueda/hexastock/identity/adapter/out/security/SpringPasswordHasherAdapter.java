package io.github.alfredorueda.hexastock.identity.adapter.out.security;

import io.github.alfredorueda.hexastock.identity.application.port.out.PasswordHasherPort;
import io.github.alfredorueda.hexastock.identity.domain.Password;
import io.github.alfredorueda.hexastock.identity.domain.PasswordHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Hashes passwords with the {@link PasswordEncoder} chosen in {@code bootstrap}. */
@Component
public class SpringPasswordHasherAdapter implements PasswordHasherPort {

    private final PasswordEncoder passwordEncoder;

    public SpringPasswordHasherAdapter(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PasswordHash hash(Password password) {
        return PasswordHash.of(passwordEncoder.encode(password.value()));
    }

    @Override
    public boolean matches(String typed, PasswordHash hash) {
        // bcrypt reads only the first bytes: without this check, a longer text would match too.
        return typed != null
                && typed.getBytes(StandardCharsets.UTF_8).length <= Password.MAX_BYTES
                && passwordEncoder.matches(typed, hash.value());
    }
}
