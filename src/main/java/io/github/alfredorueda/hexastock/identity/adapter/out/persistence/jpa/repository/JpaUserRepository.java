package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.repository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.mapper.UserMapper;
import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.springdatarepository.JpaUserSpringDataRepository;
import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Profile("jpa")
public class JpaUserRepository implements UserPort {

    private final JpaUserSpringDataRepository jpaSpringDataRepository;

    public JpaUserRepository(JpaUserSpringDataRepository jpaSpringDataRepository) {
        this.jpaSpringDataRepository = jpaSpringDataRepository;
    }

    @Override
    public Optional<User> findById(UserId id) {
        return jpaSpringDataRepository.findById(id.value()).map(UserMapper::toModelEntity);
    }

    @Override
    public Optional<User> findByEmail(EmailAddress email) {
        return jpaSpringDataRepository.findByEmail(email.value()).map(UserMapper::toModelEntity);
    }

    @Override
    public void createUser(User user) {
        try {
            // Flush now, so a taken e-mail address is reported here and not at commit time.
            jpaSpringDataRepository.saveAndFlush(UserMapper.toJpaEntity(user));
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyRegisteredException();
        }
    }
}
