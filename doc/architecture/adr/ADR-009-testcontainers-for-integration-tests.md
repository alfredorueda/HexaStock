# ADR-009: Use Testcontainers for integration tests instead of H2

## Status

Accepted

## Context

Integration tests must verify that the full application stack works correctly, including database interactions. Using an in-memory database (H2) for tests diverges from the production database (MySQL) in SQL dialect, type system, locking behaviour, and constraint handling. This can lead to tests that pass with H2 but fail against MySQL - or worse, tests that miss bugs that only manifest with MySQL.

## Decision

Use Testcontainers to run integration tests against a real MySQL 8.4 instance (`mysql:8.4.13`) (matching the repository’s local MySQL configuration). Connect via the Testcontainers JDBC URL convention:

```
jdbc:tc:mysql:8.4.13:///testdb
```

This URL delegates container lifecycle to Testcontainers. Lifecycle and reuse depend on the JDBC connections and test configuration.

Additionally, use `spring.jpa.hibernate.ddl-auto=create` (not `create-drop`) in test properties to avoid schema conflicts when multiple Spring contexts share the same container instance in a test run.

## Alternatives considered

- **H2 in MySQL compatibility mode:** Cheaper to run (no Docker required) but imperfect MySQL compatibility. Differences in stored procedure support, character sets, locking, and edge-case SQL behaviour reduce test fidelity. Standard alternative.
- **Embedded MySQL (e.g. MariaDB4j):** Provides closer compatibility than H2 but is not identical to MySQL 8.4. Testcontainers offers the exact target version. Standard alternative.
- **Shared MySQL test server:** Would provide the correct database but introduces external dependency, mutable state, and test isolation issues. Avoided.

## Consequences

**Positive:**
- Tests run against the MySQL version pinned in the local Compose configuration.
- SQL dialect, type coercion, locking behaviour, and constraint enforcement are tested faithfully.
- No need for H2-specific workarounds or compatibility mode configuration.
- Container lifecycle is automatic and transparent to test code.

**Negative:**
- Requires Docker to be available on the developer machine and CI server. The fast tests (`./mvnw test -Dgroups=fast`) run without Docker; the full build (`./mvnw verify`) needs it.
- Container startup and image downloads increase test time; measure them in the actual environment.
- CI pipeline must have Docker access (verified in `.github/workflows/build.yml` with Docker diagnostics step).

## Repository evidence

- Root `pom.xml`: `org.testcontainers:testcontainers-junit-jupiter`, `testcontainers-mysql` and `testcontainers-mongodb` (test scope). Since issue #50 the version (Testcontainers 2.0.5) is managed by Spring Boot; there is no separate Testcontainers BOM.
- `SharedMySQLContainer` (`mysql:8.4.13`) and `SharedMongoDBContainer` (MongoDB with a replica set): one container each, reused by the persistence adapter tests in `portfolio.adapter.out.persistence.jpa` and `.mongodb`
- `application-test.properties`: `spring.datasource.url=jdbc:tc:mysql:8.4.13:///testdb` with detailed comment explaining the `create` vs `create-drop` choice
- `AbstractPortfolioRestIntegrationTest.java`: `@Testcontainers`, `@ActiveProfiles({"test", "jpa", "mockfinhub"})`, `@SpringBootTest(webEnvironment = RANDOM_PORT)`
- `.github/workflows/build.yml`: Docker diagnostics step (`docker version`, `docker info`) verifying container runtime availability
- `README.md`: Docker listed for database-backed execution, not for domain-only tests
- `CI_SETUP.md`: Notes on Docker availability in GitHub Actions runners

## Relation to other specifications

- **Gherkin:** Gherkin scenarios are verified through integration tests that use Testcontainers. This ADR ensures the tests exercise the real database, giving Gherkin scenarios high-fidelity verification.
- **OpenAPI:** Integration tests validate the API contract endpoints against the real database.
- **PlantUML:** Not directly related.
