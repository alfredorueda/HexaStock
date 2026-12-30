# Architecture Decision Records (ADRs) - Index

Each ADR records one significant HexaStock decision: its context, rationale, alternatives and consequences.

{% hint style="info" %}

**Start with** ADR-017 (features and layers), ADR-003 (hexagonal boundaries) and ADR-004 (domain model). Read concurrency decisions only after following one sale.

{% endhint %}

![The nineteen ADRs grouped into architecture, domain and API, platform, data and runtime, and testing; ADR-017 and ADR-018 replace older records](../../../.gitbook/assets/arch-adr-map.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-adr-map.svg)

These records describe implemented choices; alternative comparisons are design analysis, not evidence that every alternative was prototyped or benchmarked.

## What is an ADR?

A short document about one architectural decision: the context, the decision, the alternatives considered and the consequences. ADRs are numbered in order and never deleted; a superseded decision gets a new status.

## How ADRs relate to other specifications

The HexaStock project uses multiple specification artifacts that complement each other:

| Specification | What it defines | Example |
|--------------|----------------|---------|
| **Gherkin features** (`doc/features/`) | *What* the system does (behavior) | "Shares are consumed from lots in FIFO order" |
| **OpenAPI contract** (`doc/openapi.yaml`) | *What* the API looks like (contract) | `POST /api/portfolios/{id}/sales` request/response schema |
| **PlantUML diagrams** (`doc/tutorial/*/diagrams/`) | *How* the structure looks (visualization) | Domain model class diagram, hexagonal architecture layers |
| **ADRs** (this directory) | *Why* a decision was made (rationale) | Why FIFO over LIFO? Why pessimistic locking over optimistic? |
| **Technical architecture reference** (`doc/architecture/TECHNICAL-ARCHITECTURE-SPECIFICATION.md`) | *How* everything fits together (guided reference) | Reading route, role of each artifact, domain scope, extension backlog |

ADRs do not duplicate content from Gherkin, OpenAPI, or PlantUML. Instead, each ADR includes a "Relation to other specifications" section explaining how it connects to these artifacts.

## ADR index

| # | Title | Status | Summary |
|---|-------|--------|---------|
| [ADR-001](ADR-001-use-java-21-as-baseline-runtime.md) | Use Java 21 as the baseline runtime | Superseded by ADR-018 | Java 21 LTS for modern language features (records, pattern matching) and Spring Boot 3.x compatibility |
| [ADR-002](ADR-002-use-spring-boot-3-as-application-framework.md) | Use Spring Boot 3 as the application framework | Superseded by ADR-018 | Spring Boot 3.5.0 for DI, web, JPA, caching, testing, and profiles; Spring-specific code confined to adapters and bootstrap |
| [ADR-003](ADR-003-adopt-hexagonal-architecture.md) | Adopt Hexagonal Architecture | Accepted (enforcement superseded by ADR-017) | Ports and Adapters pattern; now applied inside each feature and enforced by ArchUnit |
| [ADR-004](ADR-004-rich-domain-model-with-ddd.md) | Rich domain model with DDD | Accepted | DDD tactical patterns with aggregate root (Portfolio), entities (Holding, Lot), value objects (Money, Ticker, etc.), and domain services |
| [ADR-005](ADR-005-rest-api-with-rfc7807-errors.md) | REST API with RFC 7807 errors | Accepted | REST primary adapter with separate DTO layer and RFC 7807 ProblemDetail for structured error responses |
| [ADR-006](ADR-006-multi-module-maven-build.md) | Multi-module Maven build | Superseded by ADR-017 | Seven child Maven modules encoding architectural boundaries with compile-time dependency enforcement |
| [ADR-007](ADR-007-domain-module-zero-framework-dependencies.md) | Keep domain production code free of frameworks | Accepted | Domain production code has no framework dependency; test dependencies are scoped separately |
| [ADR-008](ADR-008-mysql-jpa-with-domain-persistence-mapping.md) | MySQL/JPA with domain-persistence mapping | Accepted | MySQL 8.4 LTS via Spring Data JPA with separate JPA entity model and explicit static mappers |
| [ADR-009](ADR-009-testcontainers-for-integration-tests.md) | Testcontainers for integration tests | Accepted | Real MySQL 8.4 in Testcontainers instead of H2, for high-fidelity integration testing |
| [ADR-010](ADR-010-archunit-architecture-fitness-tests.md) | ArchUnit architecture fitness tests | Accepted (rule list superseded by ADR-017) | Use ArchUnit rules as part of the build; the current rules are listed in the architecture map, and ADR-017 explains why they changed |
| [ADR-011](ADR-011-fifo-lot-accounting-for-stock-sales.md) | FIFO lot accounting for stock sales | Accepted | First-In-First-Out lot consumption for sell operations, implemented as a domain rule in Holding.sell() |
| [ADR-012](ADR-012-pessimistic-locking-for-aggregate-consistency.md) | Pessimistic locking for aggregate consistency | Accepted | PESSIMISTIC_WRITE lock on every single-portfolio lookup (writes, reads and reporting) to prevent lost updates in concurrent scenarios |
| [ADR-013](ADR-013-cache-stock-prices-with-caffeine.md) | Cache stock prices with Caffeine | Accepted | Local Caffeine cache with 5-minute TTL and 1,000 entry limit for external stock price API responses |
| [ADR-014](ADR-014-specification-ref-traceability-annotation.md) | @SpecificationRef traceability annotation | Accepted | Custom repeatable annotation linking JUnit tests to Gherkin scenario identifiers at DOMAIN and INTEGRATION levels |
| [ADR-015](ADR-015-explicit-bean-wiring-via-configuration.md) | Explicit bean wiring via @Configuration | Accepted | Application services wired via @Bean methods in SpringAppConfig, keeping services free of @Service annotations |
| [ADR-016](ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md) | Detect MongoDB conflicts and retry the use case | Accepted | `@Version` optimistic locking on Mongo documents combined with `@RetryOnWriteConflict` application annotation and bootstrap aspect; complements the JPA locking in ADR-012 |
| [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md) | Feature first, hexagonal inside, one Maven module | Accepted | `portfolio`, `marketdata`, `shared` and `bootstrap` packages in one module; portfolio uses market data only through its use cases, such as `GetStockPriceUseCase`; ArchUnit rules guard it |
| [ADR-018](ADR-018-java-25-and-spring-boot-4.md) | Java 25 and Spring Boot 4 | Accepted | Java 25, Spring Boot 4.2.1, Maven 3.9.16; what changed in retries, JSON, MongoDB and tests |
| [ADR-019](ADR-019-users-in-their-own-feature.md) | Users in their own feature | Accepted | `identity` manages accounts and sessions. The access token lasts 10 minutes by default. Refresh rotates the cookie, and `portfolio` identifies the owner by `UserId`. |

## ADR lifecycle

- **Accepted:** Decision is current and in effect.
- **Superseded:** Decision has been replaced by a newer ADR (the superseding ADR is linked).
- **Deprecated:** Decision is no longer relevant due to scope change.
- **Proposed:** Decision is under discussion and not yet accepted.

ADR-001, ADR-002 and ADR-006 are **Superseded**; ADR-003 and ADR-010 are partly superseded by ADR-017. Superseded records stay as history: their file paths and module names describe the old layout.

## Potential future ADRs

The following areas are identified as implicit decisions that could benefit from formal ADRs (see the [extension backlog](../TECHNICAL-ARCHITECTURE-SPECIFICATION.md#extension-backlog) of the technical architecture reference):

- API versioning strategy
- Database schema migration approach (Flyway/Liquibase)
- Resilience patterns for external API calls (circuit breaker, retry)
- Deployment strategy (containerization, orchestration)
- Domain events and event-driven decoupling

## Contributing

When adding a new ADR:

1. Use the next sequential number.
2. Follow the existing template: Status, Context, Decision, Alternatives considered, Consequences, Repository evidence, Relation to other specifications.
3. Every statement must be grounded in repository evidence (file paths, code snippets, configuration).
4. Update this index.
5. If the ADR supersedes an existing one, update the status of both.
