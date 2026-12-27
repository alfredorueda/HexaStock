package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.repository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.mapper.UserDocumentMapper;
import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoUserSpringDataRepository;
import io.github.alfredorueda.hexastock.identity.application.exception.EmailAlreadyRegisteredException;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.identity.domain.EmailAddress;
import io.github.alfredorueda.hexastock.identity.domain.User;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Profile("mongodb")
public class MongoUserRepository implements UserPort {

    private final MongoUserSpringDataRepository mongoSpringDataRepository;

    public MongoUserRepository(MongoUserSpringDataRepository mongoSpringDataRepository) {
        this.mongoSpringDataRepository = mongoSpringDataRepository;
    }

    @Override
    public Optional<User> findById(UserId id) {
        return mongoSpringDataRepository.findById(id.value()).map(UserDocumentMapper::toModelEntity);
    }

    @Override
    public Optional<User> findByEmail(EmailAddress email) {
        return mongoSpringDataRepository.findByEmail(email.value()).map(UserDocumentMapper::toModelEntity);
    }

    @Override
    public void createUser(User user) {
        try {
            mongoSpringDataRepository.insert(UserDocumentMapper.toDocument(user));
        } catch (DuplicateKeyException e) {
            throw new EmailAlreadyRegisteredException();
        }
    }
}
