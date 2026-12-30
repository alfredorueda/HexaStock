# ADR-010: Enforce architecture rules with ArchUnit fitness tests

## Status

Accepted. Superseded in part by [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md): the seven layer rules below were replaced by numbered rules (fourteen today, plus 6b and 11b) for features, layers and the Portfolio aggregate. The current list is in [the architecture map](../ARCHITECTURE-MAP.md). The decision to use ArchUnit stands.

## Context

Hexagonal architecture dependency rules (ADR-003) must be continuously enforced, not just at code review time. Without automated enforcement, architectural erosion occurs as developers add convenient but rule-violating imports. The project needs a mechanism that fails the build when architectural constraints are violated.

## Decision

> **Update (issue #50):** The seven rules below are the old list. Today fourteen numbered rules (plus rules 6b and 11b) check the layers inside each feature, the borders between features, cycles, package coverage, who may rebuild a stored portfolio (rule 13: only the persistence adapters) and that every portfolio use case takes the user first (rule 14). They are listed in [the architecture map](../ARCHITECTURE-MAP.md) and explained in [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md). Everything is now one Maven module, so a forbidden import compiles. These tests are what fail the build. Run them alone with `./mvnw test -Dgroups=architecture`; CI runs them as its own "Architecture rules" step.

Use ArchUnit to express and enforce architectural rules as JUnit tests. These tests run as part of the standard `mvn verify` cycle and fail the build on any violation.

The original design grouped seven rules into three sets.

**Domain independence:**

1. Domain does not depend on Application
2. Domain does not depend on Adapters
3. Domain does not depend on Spring

**Application independence:**

4. Application does not depend on Adapters
5. Application does not depend on Spring

**Adapter isolation:**

6. Inbound adapters do not depend on outbound adapters
7. Outbound adapters do not depend on inbound adapters

Those rules used package patterns matching the original naming convention (e.g. `..model..` for domain, `..adapter.in..` for inbound).

## Alternatives considered

- **Code review only:** Human-mediated enforcement that does not scale and is error-prone. Insufficient for a team project. Standard practice, but not sufficient alone.
- **Java Platform Module System (JPMS):** Provides compile-time and runtime encapsulation. More powerful but harder to configure with Spring Boot, which relies on classpath scanning. Before issue #50, the Maven multi-module structure also gave build-level separation; today ArchUnit's package-level static analysis is the only automatic architecture check. Standard alternative.
- **Custom Maven Enforcer rules:** Would provide build-time checks but requires writing custom plugins. ArchUnit provides a more expressive, JUnit-integrated DSL. Standard alternative.

## Consequences

**Positive:**
- The architecture tests fail on dependencies forbidden by their rules. Compiling alone does not run those tests.
- Rules are expressed alongside other tests, making them visible and maintainable.
- The JUnit-based API is familiar to developers.
- New rules can be added incrementally (e.g. "no `System.out` in production code", "all entities must have a no-arg constructor").

**Negative:**
- ArchUnit adds a test-scope dependency.
- Rules must be updated if package naming conventions change.
- Static analysis cannot catch all architectural violations (e.g. runtime reflection). The original seven rules left gaps between outbound adapters. The current rule 6b checks dependencies between adapter packages.

## Repository evidence

> **Update (issue #50):** The first two bullets below describe the old layout. Today:
>
> - root [`pom.xml`](https://github.com/alfredorueda/HexaStock/blob/main/pom.xml): `com.tngtech.archunit:archunit` version `1.5.1` (test scope);
> - [`ArchitectureRules`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java): every rule, defined once; every package pattern starts at the HexaStock root, so library packages such as `org.springframework.data.domain` are never taken for HexaStock layers;
> - `HexagonalArchitectureTest` (rules 1–7, 6b, 13 and 14), `FeatureBoundariesTest` (rules 8–11b) and `ArchitectureCoverageTest` (rule 12) run the rules on the production classes;
> - `ArchitectureRulesCatchViolationsTest` runs rules 1, 3, 5, 6b, 8, 9, 10, 11, 13 and 14 on deliberately broken classes in `architecture/forbidden/` (test tree only) to prove they fail;
> - all 60 architecture tests are tagged `architecture` and `fast`;
> - `.github/workflows/build.yml`: "Architecture rules" step.

- `bootstrap/pom.xml`: `com.tngtech.archunit:archunit-junit5` version `1.3.0` (test scope)
- `HexagonalArchitectureTest.java`: Full test class with:
  - `@Nested class DomainLayer` (3 tests)
  - `@Nested class ApplicationLayer` (2 tests)
  - `@Nested class AdapterIsolation` (2 tests)
  - Class import scoped to `io.github.alfredorueda.hexastock`
- `CONTRIBUTING.md`: References architecture tests as a mandatory quality gate

## Relation to other specifications

- **Gherkin:** Not directly related. ArchUnit tests enforce structural rules, not behavioral ones.
- **OpenAPI:** Not directly related.
- **PlantUML:** Architecture diagrams visualize the same dependency structure that ArchUnit tests enforce. The tests check the implemented rules against imported bytecode. They do not parse diagrams or enforce every dependency a diagram might suggest. The ADR and PlantUML diagrams express the same intent through different mechanisms.
