# ADR-006: Use multi-module Maven build to enforce architectural boundaries

## Status

Superseded by [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md). HexaStock is now one Maven module organized by feature. This record is kept as history.

## Context

HexaStock wanted to enforce its dependency rules at compile time. Package names and code reviews alone cannot prevent an accidental dependency. Separate build modules can restrict the compile classpath, complementing ArchUnit checks on compiled classes.

## Decision

Structure the project as a multi-module Maven build with seven child modules, each representing an architectural layer or adapter:

| Module | Role |
|--------|------|
| `domain` | Domain model. No framework dependencies. |
| `application` | Ports and services; production dependencies include `domain` and Jakarta Transactions. |
| `adapters-inbound-rest` | REST adapter. Depends on `application`. |
| `adapters-outbound-persistence-jpa` | JPA adapter. Depends on `application`. |
| `adapters-outbound-persistence-mongodb` | MongoDB adapter. Depends on `application`. |
| `adapters-outbound-market` | Market adapter. Depends on `application`. |
| `bootstrap` | Composition root. Depends on all modules. |

The root POM defines shared properties, dependency management, and plugin configuration. Children also inherit dependencies declared in the parent, including the test starter.

Additionally, the `domain` module publishes a `test-jar` containing shared test annotations (`@SpecificationRef`, `TestLevel`) that other modules reuse.

## Alternatives considered

- **Single module with package-only separation:** Simpler build but no compile-time enforcement of dependency rules. A developer could accidentally import a persistence class in the domain. Standard alternative.
- **Gradle multi-project build:** Could also restrict compile dependencies between projects. The team would need to change build tooling.
- **Java Platform Module System (JPMS):** Can enforce module readability and package exports. Reflective access by frameworks may require opening selected packages.

## Consequences

**Positive:**
- The declared classpath prevents domain source from importing unavailable application or adapter types. Changing dependency declarations can weaken that boundary; review and ArchUnit complement it.
- Each module has a clear, documented purpose (see `<description>` tags in each `pom.xml`).
- Modules can be targeted with Maven selectors. This repository versions them together in one reactor.
- Adapter modules can be swapped or removed without affecting the core.

**Negative:**
- More POM files to maintain (8 total: parent plus seven children).
- Inter-module dependency management requires the `dependencyManagement` section in the root POM.
- Running a module outside the reactor may require `mvnw install` for sibling artifacts first (documented in README).

## Repository evidence

- `pom.xml`: `<packaging>pom</packaging>`, `<modules>` block listing 7 modules
- `domain/pom.xml`: no production framework dependencies; test dependencies inherited from the parent; `maven-jar-plugin` with `test-jar` execution
- `application/pom.xml`: depends only on `hexastock-domain` and standard `jakarta.transaction-api`; `<description>` states "Application layer: input/output ports (use cases) and application services"
- `adapters-inbound-rest/pom.xml`: depends on `hexastock-application`; `<description>` states "Inbound REST adapter"
- `adapters-outbound-persistence-jpa/pom.xml`: depends on `hexastock-application`; `<description>` states "Outbound JPA persistence adapter"
- `adapters-outbound-market/pom.xml`: depends on `hexastock-application`; `<description>` states "Outbound market adapter"
- `bootstrap/pom.xml`: depends on all 6 other modules; `<description>` states "Composition root"
- `README.md`: explains the two-command build process (`mvnw install` then `spring-boot:run`)

## Relation to other specifications

- **Gherkin:** Module structure is transparent to behavioral specifications.
- **OpenAPI:** The REST adapter module is the one that implements the OpenAPI contract.
- **PlantUML:** Architecture diagrams show logical layers. Maven modules are the physical enforcement of those layers. This ADR bridges the conceptual (PlantUML) and physical (Maven) views.
