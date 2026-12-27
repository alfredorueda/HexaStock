package io.github.alfredorueda.hexastock.portfolio.persistence;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Common setup of the repository tests: only the JPA part of the application, on a real
 * MySQL 8.4 started by Testcontainers ({@link SharedMySQLContainer}).
 *
 * <ul>
 *   <li>{@code @DataJpaTest} starts the entities, the converters and the Spring Data
 *       repositories, but no controllers or services. Each test runs in a transaction
 *       that is rolled back at the end, so the tests do not see each other's data.</li>
 *   <li>{@code @AutoConfigureTestDatabase(replace = NONE)} keeps the MySQL database
 *       instead of an in-memory one: locks and SQL behave as in production.</li>
 * </ul>
 *
 * <p>All repository tests extend this class, so they share one Spring context and one
 * database schema.</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
abstract class AbstractRepositoryTest {

    @DynamicPropertySource
    static void dbProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedMySQLContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedMySQLContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedMySQLContainer.INSTANCE::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create");
    }
}
