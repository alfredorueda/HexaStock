# ADR-008: Use MySQL with Spring Data JPA and explicit domain-persistence mapping

## Status

Accepted

## Context

The system manages financial portfolio data (portfolios, holdings, lots, transactions) that must be durably persisted. The persistence mechanism must support transactional consistency for financial operations, handle aggregate-level persistence, and maintain an anti-corruption layer that prevents JPA annotations from leaking into the domain model.

## Decision

Use MySQL 8.4 LTS (image `mysql:8.4.13`) as the relational database, accessed via Spring Data JPA with Hibernate. Maintain a separate JPA entity model with explicit mapper classes that convert between domain objects and persistence entities.

Key implementation decisions:

- **Profile-gated activation:** The JPA repository adapter is activated only when the `jpa` Spring profile is active (`@Profile("jpa")`).
- **Separate entity model:** `PortfolioJpaEntity`, `HoldingJpaEntity`, `LotJpaEntity`, `TransactionJpaEntity` mirror domain types but carry JPA annotations.
- **Static mappers:** `PortfolioMapper`, `HoldingMapper`, `LotMapper`, `TransactionMapper` perform bidirectional mapping.
- **Aggregate-level persistence:** `cascade = ALL, orphanRemoval = true` on `@OneToMany` relationships propagates persistence operations and removes deleted children. Loading uses lazy collections; atomicity additionally depends on the transaction boundary.
- **Docker Compose for local development:** MySQL container defined in `docker-compose.yml`.

## Alternatives considered

- **PostgreSQL:** Spring Data JPA can also run on PostgreSQL with a suitable JPA provider. HexaStock ships the MySQL driver and tests this adapter against MySQL. A PostgreSQL migration would need its own driver and configuration, plus checks of the schema, mappings and locking under concurrent sales.
- **H2 (in-memory for tests):** Many Spring projects use H2 for tests. The project uses Testcontainers with real MySQL instead, for higher-fidelity testing. See ADR-009.
- **JPA annotations directly on domain entities:** This removes the separate domain-to-JPA mapping step and introduces a persistence dependency in the domain (see ADR-007). The [layered example](../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) keeps business rules in those entities.
- **jOOQ or JDBC Template:** Would give more SQL control but loses automatic dirty-checking and cascade management that simplifies aggregate persistence.

## Consequences

**Positive:**
- Domain model remains free of JPA annotations.
- Cascades propagate saves to child entities. Locking and transaction boundaries supply the separate concurrency and atomicity guarantees.
- The active profile selects a persistence adapter at startup. Changing profiles does not migrate stored data.
- Mapper classes serve as an anti-corruption layer, preventing persistence concerns from leaking into the domain.
- `orphanRemoval = true` ensures that depleted lots (removed during FIFO sell) are deleted from the database.

**Negative:**
- Maintaining two parallel object models (domain and JPA) creates duplication.
- Mapper code is boilerplate that must be manually updated when domain types change.
- Hibernate's merge/attach semantics can introduce subtle persistence bugs.

## Repository evidence

- Package: `portfolio.adapter.out.persistence.jpa` (`entity`, `mapper`, `repository`, `springdatarepository`). Before issue #50 this code was the `adapters-outbound-persistence-jpa` Maven module.
- `docker-compose.yml`: `image: mysql:8.4.13`, port `127.0.0.1:3307:3306`
- Version history: the project started on MySQL 8.0.32. It moved to the 8.4 long-term-support line in December 2026, because [MySQL 8.0 reached end of life in April 2026](https://blogs.oracle.com/mysql/upgrading-mysql-heatwave-high-availability-from-mysql-8-0-46-to-mysql-8-4-lts). No schema or query change was needed.
- `application.properties`: `spring.datasource.url=jdbc:mysql://localhost:3307/hexaStock?createDatabaseIfNotExist=true`
- Root `pom.xml`: `spring-boot-starter-data-jpa`, `mysql-connector-j` (runtime scope, version managed by Spring Boot)
- [`JpaPortfolioRepository.java`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java): implements `PortfolioPort`, annotated `@Component @Profile("jpa")`
- `PortfolioJpaEntity.java`: `@Entity @Table(name = "portfolio")`, `@OneToMany(cascade = ALL, orphanRemoval = true)`
- `PortfolioMapper.java`: static `toModelEntity()` and `toJpaEntity()` methods
- `JpaPortfolioSpringDataRepository.java`: extends `JpaRepository<PortfolioJpaEntity, String>`

## Relation to other specifications

- **Gherkin:** Gherkin scenarios describe behavior in persistence-agnostic terms. Integration tests exercise the full persistence path, verifying that Gherkin-specified behavior survives round-trip persistence.
- **OpenAPI:** No direct relation. The API contract is persistence-agnostic.
- **PlantUML:** Persistence class diagrams (if present under `doc/tutorial/`) show the JPA entity model. This ADR explains why a separate entity model exists.
