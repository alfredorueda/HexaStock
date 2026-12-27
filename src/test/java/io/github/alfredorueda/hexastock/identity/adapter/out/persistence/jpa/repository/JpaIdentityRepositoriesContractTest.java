package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.repository;

import io.github.alfredorueda.hexastock.identity.application.port.out.AbstractIdentityPortsContractTest;
import io.github.alfredorueda.hexastock.identity.application.port.out.SessionPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.SharedMySQLContainer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Runs the user and session contract against a real MySQL, like the portfolio contract tests. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaUserRepository.class, JpaSessionRepository.class})
@ActiveProfiles("jpa")
@DisplayName("JPA user and session repositories (Testcontainers MySQL)")
class JpaIdentityRepositoriesContractTest extends AbstractIdentityPortsContractTest {

    @DynamicPropertySource
    static void dbProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedMySQLContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedMySQLContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedMySQLContainer.INSTANCE::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create");
    }

    @Autowired
    private JpaUserRepository userRepository;

    @Autowired
    private JpaSessionRepository sessionRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Override
    protected UserPort userPort() {
        return userRepository;
    }

    @Override
    protected SessionPort sessionPort() {
        return sessionRepository;
    }

    @Override
    protected void forgetWhatIsInMemory() {
        entityManager.flush();
        entityManager.clear();
    }

    @Override @Test protected void user_roundTrip()       { super.user_roundTrip(); }
    @Override @Test protected void user_unknown()         { super.user_unknown(); }
    @Override @Test protected void user_emailIsUnique()   { super.user_emailIsUnique(); }
    @Override @Test protected void user_accentsCount()    { super.user_accentsCount(); }
    @Override @Test protected void session_roundTrip()    { super.session_roundTrip(); }
    @Override @Test protected void session_delete()       { super.session_delete(); }
}
