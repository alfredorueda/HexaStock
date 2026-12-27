package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.repository;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.SharedMySQLContainer;
import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.entity.PortfolioJpaEntity;
import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.springdatarepository.JpaPortfolioSpringDataRepository;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JPA-specific integration tests that verify behavior unique to the
 * relational/JPA adapter and are <em>not</em> part of the port contract.
 *
 * <p>These tests run against real MySQL via Testcontainers because the
 * features under test (pessimistic locking, InnoDB row-level locks)
 * cannot be faithfully verified with H2.</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaPortfolioRepository.class)
@ActiveProfiles("jpa")
@DisplayName("JPA-specific – pessimistic locking (Testcontainers MySQL)")
class JpaPessimisticLockingTest {

    @DynamicPropertySource
    static void dbProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedMySQLContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedMySQLContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedMySQLContainer.INSTANCE::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create");
    }

    @Autowired
    private JpaPortfolioSpringDataRepository springDataRepository;

    @Autowired
    private JpaPortfolioRepository repository;

    @Autowired
    private EntityManager em;

    private static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 15, 10, 0);

    @Test
    @DisplayName("findByIdForUpdate acquires a pessimistic lock on the row")
    void findByIdForUpdate_acquiresPessimisticLock() {
        // Arrange: persist a portfolio
        PortfolioJpaEntity entity = new PortfolioJpaEntity("p-lock", "user-alice", "LockTest",
                new BigDecimal("1000.00"), NOW);
        springDataRepository.saveAndFlush(entity);
        em.clear();

        // Act: retrieve with pessimistic lock
        var locked = springDataRepository.findByIdForUpdate("p-lock");

        // Assert: the entity is returned, and this transaction holds the write lock on it
        assertThat(locked).isPresent();
        assertThat(locked.get().getId()).isEqualTo("p-lock");
        assertThat(em.getLockMode(locked.get())).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    @DisplayName("the adapter loads a portfolio with a write lock on its row")
    void getPortfolioById_locksTheRow() {
        springDataRepository.saveAndFlush(new PortfolioJpaEntity("p-lock", "user-alice", "LockTest",
                new BigDecimal("1000.00"), NOW));
        em.clear();

        assertThat(repository.getPortfolioById(PortfolioId.of("p-lock"))).isPresent();

        PortfolioJpaEntity loaded = em.find(PortfolioJpaEntity.class, "p-lock");
        assertThat(em.getLockMode(loaded)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    @DisplayName("findByIdForUpdate returns empty for nonexistent ID (no lock acquired)")
    void findByIdForUpdate_nonexistent_returnsEmpty() {
        assertThat(springDataRepository.findByIdForUpdate("no-such")).isEmpty();
    }
}
