package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.repository;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.SharedMySQLContainer;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.AbstractTransactionPortContractTest;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * JPA/MySQL concrete implementation of the {@link TransactionPort} contract tests.
 *
 * <p>Runs the technology-agnostic contract defined in
 * {@link AbstractTransactionPortContractTest} against a real MySQL 8
 * instance managed by Testcontainers.</p>
 *
 * <p>Each test method delegates to the inherited contract assertion.
 * The override is necessary so that Spring's
 * {@code TransactionalTestExecutionListener} resolves {@code @Transactional}
 * from this class (via {@code @DataJpaTest}) rather than from the
 * framework-agnostic abstract superclass which has no Spring annotations.</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaTransactionRepository.class)
@ActiveProfiles("jpa")
@DisplayName("JpaTransactionRepository – TransactionPort contract (Testcontainers MySQL)")
class JpaTransactionRepositoryContractTest extends AbstractTransactionPortContractTest {

    @DynamicPropertySource
    static void dbProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedMySQLContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedMySQLContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedMySQLContainer.INSTANCE::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create");
    }

    @Autowired
    private JpaTransactionRepository repository;

    @Autowired
    private EntityManager entityManager;

    /** Writes and forgets what Hibernate keeps in memory, so that every read comes from MySQL. */
    @Override
    protected TransactionPort port() {
        entityManager.flush();
        entityManager.clear();
        return repository;
    }

    @Override @Test protected void depositRoundTrip()                  { super.depositRoundTrip(); }
    @Override @Test protected void purchaseRoundTrip()                 { super.purchaseRoundTrip(); }
    @Override @Test protected void saleRoundTrip()                     { super.saleRoundTrip(); }
    @Override @Test protected void otherPortfolio_isLeftOut()          { super.otherPortfolio_isLeftOut(); }
    @Override @Test protected void unknownPortfolio_returnsEmptyList() { super.unknownPortfolio_returnsEmptyList(); }
}
