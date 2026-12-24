package cat.gencat.agaur.hexastock.identity.adapter.out.security;

import cat.gencat.agaur.hexastock.identity.application.port.out.PasswordHasherPort;
import cat.gencat.agaur.hexastock.identity.domain.Password;
import cat.gencat.agaur.hexastock.identity.domain.PasswordHash;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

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
        return typed != null && passwordEncoder.matches(typed, hash.value());
    }
}
