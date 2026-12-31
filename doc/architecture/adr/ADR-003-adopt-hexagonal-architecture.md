# ADR-003: Adopt Hexagonal Architecture with strict dependency inversion

## Status

Accepted. Superseded in part by [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md): Hexagonal Architecture still applies, now inside each feature, and Maven modules no longer enforce it. ArchUnit does. Module names and `..model..` patterns below describe the old layout.

## Context

The project models a financial domain with multiple external dependencies (REST API, relational database, external stock price APIs). Business rules must remain isolated from infrastructure concerns to enable independent testing, adapter interchangeability, and long-term evolvability. A structural approach is needed to enforce this isolation at build time and test time, not just by convention.

## Decision

> **Update (issue #50):** Point 1 and the `..model..` pattern in point 2 describe the old layout; domain packages are now `..domain..`. Today there is one Maven module. Packages are feature first (`portfolio`, `marketdata`, `identity`), with a hexagon inside each feature (`domain`, `application`, `adapter`), plus the `shared` package and the `bootstrap` wiring package. A reference to a public type in another package can compile even if a rule forbids the dependency. ArchUnit checks the resulting class files. An unused import alone does not create that dependency. The compile-time check in the last positive consequence below is therefore history. See [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md) and [the architecture map](../ARCHITECTURE-MAP.md).

Adopt Hexagonal Architecture (Ports and Adapters) as the primary architectural style. Enforce the dependency rule at three levels:

1. **Maven modules** - separate modules for domain, application, inbound adapters, outbound adapters, and bootstrap.
2. **Package conventions** - `..model..` for domain, `..application..` for application, `..adapter.in..` and `..adapter.out..` for adapters.
3. **ArchUnit fitness tests** - automated tests that fail the build if dependency rules are violated.

Dependencies flow strictly inward: adapters depend on ports, ports are defined by the application layer, the application layer depends on the domain, and domain production code uses the JDK without framework dependencies. Test dependencies are a separate concern.

## Alternatives considered

- **Layered architecture with Spring Data repositories.** In the [teaching version](../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md), application services depend on the persistence layer. Rich JPA entities apply the same trading rules. Choosing ports on `main` lets the application own the persistence interface while retaining the [domain model decision](ADR-004-rich-domain-model-with-ddd.md).
- **Clean Architecture:** Martin’s [dependency rule](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html) distinguishes levels of policy and requires source dependencies to point inward. Cockburn emphasizes the application boundary and the conversations at its ports. Both ideas inform our design.
- **Modular monolith:** This describes module boundaries within a deployment. HexaStock can be deployed as one application while still using ports inside its features. Without an explicit port, replacing a concrete dependency may require changing its callers.

## Consequences

**Positive:**
- The domain compiles with the JDK alone. Its tests can run with JUnit without a database.
- Adapters are interchangeable: multiple stock price providers (Finnhub, AlphaVantage, mock) implement the same port.
- ArchUnit detects regressions covered by its rules when the tests run.
- In the original multi-module build, a type missing from the compile classpath caused compilation to fail. Today the [boundary lesson](../../learning/LESSON-GUARD-THE-BOUNDARIES.md) shows a forbidden dependency that compiles.

**Negative:**
- More packages and more files than a flat structure (before issue #50, also more Maven modules).
- Our separate HTTP, domain and JPA representations require translation code. This cost follows from our choice of representations.
- Contributors must understand the architectural constraints before contributing.

## Repository evidence

> **Update (issue #50):** The first four bullets describe the old modules. Today:
>
> - the root [`pom.xml`](https://github.com/alfredorueda/HexaStock/blob/main/pom.xml) is the only module;
> - the rules are defined once in [`ArchitectureRules`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) and run by `HexagonalArchitectureTest` (rules 1–7, 6b, 13 and 14), `FeatureBoundariesTest` (rules 8–11b) and `ArchitectureCoverageTest` (rule 12);
> - the ports keep their names and now live in `portfolio.application.port.in/out` and `marketdata.application.port.in/out`; `identity` follows the same pattern;
> - the composition root is [`SpringAppConfig`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) in the `bootstrap` package.

- Root `pom.xml`: 7 modules (`domain`, `application`, `adapters-inbound-rest`, `adapters-outbound-persistence-jpa`, `adapters-outbound-persistence-mongodb`, `adapters-outbound-market`, `bootstrap`)
- `domain/pom.xml`: no dependencies on Spring, JPA, or any adapter module
- `application/pom.xml`: depends only on `hexastock-domain` and standard `jakarta.transaction-api`
- `HexagonalArchitectureTest.java`: 7 ArchUnit rules enforcing:
  - Domain does not depend on application, adapters, or Spring
  - Application does not depend on adapters or Spring
  - Inbound adapters do not depend on outbound adapters (and vice versa)
- `CONTRIBUTING.md`: dependency direction and review guidance. Maven declarations can be changed; ArchUnit checks specific package dependencies, not every possible form of coupling.
- Input ports: `PortfolioLifecycleUseCase`, `CashManagementUseCase`, `PortfolioStockOperationsUseCase`, `ReportingUseCase`, `GetStockPriceUseCase`, `TransactionUseCase`
- Output ports: `PortfolioPort`, `TransactionPort`, `StockPriceProviderPort`
- `SpringAppConfig.java`: explicit wiring of services to ports (composition root pattern)

## Relation to other specifications

- **Gherkin:** Behavioral specifications are independent of architecture. However, the architectural separation enables domain-level tests and integration-level tests to verify the same Gherkin scenario at different layers.
- **OpenAPI:** The API contract is implemented by the inbound REST adapter, which is explicitly separated from the domain by the port boundary.
- **PlantUML:** Architecture diagrams under `doc/tutorial/sellStocks/diagrams/` (e.g. `hexastock-hexagonal-architecture.puml`) visualize the same port-and-adapter structure this ADR formalizes. The ADR documents the decision and enforcement mechanism; PlantUML visualizes the result.
