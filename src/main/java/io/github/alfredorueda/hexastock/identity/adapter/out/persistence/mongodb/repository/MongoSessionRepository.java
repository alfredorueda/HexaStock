package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.repository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.mapper.SessionDocumentMapper;
import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoSessionSpringDataRepository;
import io.github.alfredorueda.hexastock.identity.application.port.out.SessionPort;
import io.github.alfredorueda.hexastock.identity.domain.Session;
import io.github.alfredorueda.hexastock.identity.domain.SessionId;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Stores sessions in MongoDB.
 *
 * <p>Nothing is locked while reading. If two transactions read the same session and both
 * write it, MongoDB rejects the second one with a write conflict, and
 * {@code @RetryOnWriteConflict} runs that use case again on the new state (ADR-016).</p>
 */
@Component
@Profile("mongodb")
public class MongoSessionRepository implements SessionPort {

    private final MongoSessionSpringDataRepository mongoSpringDataRepository;

    public MongoSessionRepository(MongoSessionSpringDataRepository mongoSpringDataRepository) {
        this.mongoSpringDataRepository = mongoSpringDataRepository;
    }

    @Override
    public Optional<Session> findById(SessionId id) {
        return mongoSpringDataRepository.findById(id.value()).map(SessionDocumentMapper::toModelEntity);
    }

    @Override
    public void saveSession(Session session) {
        mongoSpringDataRepository.save(SessionDocumentMapper.toDocument(session));
    }

    @Override
    public void deleteSession(SessionId id) {
        mongoSpringDataRepository.deleteById(id.value());
    }
}
