package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.repository;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.mapper.SessionMapper;
import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.jpa.springdatarepository.JpaSessionSpringDataRepository;
import cat.gencat.agaur.hexastock.identity.application.port.out.SessionPort;
import cat.gencat.agaur.hexastock.identity.domain.Session;
import cat.gencat.agaur.hexastock.identity.domain.SessionId;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Stores sessions in MySQL. Reading one locks its row until the transaction ends, as portfolios do (ADR-012). */
@Component
@Profile("jpa")
public class JpaSessionRepository implements SessionPort {

    private final JpaSessionSpringDataRepository jpaSpringDataRepository;

    public JpaSessionRepository(JpaSessionSpringDataRepository jpaSpringDataRepository) {
        this.jpaSpringDataRepository = jpaSpringDataRepository;
    }

    @Override
    public Optional<Session> findById(SessionId id) {
        return jpaSpringDataRepository.findByIdForUpdate(id.value()).map(SessionMapper::toModelEntity);
    }

    @Override
    public void saveSession(Session session) {
        jpaSpringDataRepository.save(SessionMapper.toJpaEntity(session));
    }

    @Override
    public void deleteSession(SessionId id) {
        jpaSpringDataRepository.deleteById(id.value());
    }
}
