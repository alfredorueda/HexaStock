# ADR-007: Keep domain production code free of frameworks

## Status

Accepted; dependency scope clarified against `main`.

## Context

Both [versions of the sale](../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) can test FIFO without a web server or database. On `main` we also want the domain classes to compile without JPA or Spring. That keeps the choice of persistence technology outside the domain.

## Decision

> **Update (issue #50):** There is no separate `domain` Maven module any more. Domain code lives in `portfolio.domain`, `marketdata.domain`, `identity.domain` and `shared.domain`, inside one module whose classpath also holds Spring and JPA. So a Spring import in the domain still compiles. ArchUnit rule 1 ("the domain is plain Java") fails the build when the tests run. It checks every `..domain..` package. See [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md) and [the architecture map](../ARCHITECTURE-MAP.md).

Domain **production code** uses JDK types and domain types, with no Spring, JPA or validation-framework dependency. Constructor and operation checks express domain constraints. Transaction demarcation belongs to application services, using Jakarta Transactions.

The policy covers production code only. Domain tests may use JUnit and the other test-scope libraries of the root `pom.xml`. `HexagonalArchitectureTest` checks production classes only, so test code is not limited by rule 1.

## Alternatives considered

- Put persistence or validation annotations on domain classes: fewer mappings, but infrastructure coupling in business types.
- Use Lombok: less handwritten code, but an additional build dependency. The model uses records where appropriate.
- Put transaction annotations on aggregate methods: would make infrastructure part of a rule that can run independently in memory.

## Consequences

Domain tests can construct ordinary objects and run without Spring or Docker. Explicit validation and persistence mappers require maintenance. This policy does not establish complete validation: each constructor and operation must still be reviewed.

Maven no longer separates the domain from the frameworks; ArchUnit does. Rule 1 is an allow list: a domain class may use only `java..` classes and HexaStock's own `domain` packages, so it catches any other library, not only Spring. The pattern starts at the HexaStock root on purpose: Spring Data's `org.springframework.data.domain` is not a HexaStock domain package. Rule 2 keeps the application, the adapters and bootstrap out of the domain. ArchUnit checks compiled dependencies. It can miss a class loaded by name through reflection or the source of a constant that `javac` inlined.

## Repository evidence

- Root `pom.xml`: one module; production and test-scope dependencies for all packages.
- [`ArchitectureRules`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java): rules 1 and 2 for every domain package, run by `HexagonalArchitectureTest`.
- `ArchitectureRulesCatchViolationsTest`: shows that rule 1 rejects a deliberately broken domain class that uses Spring (test tree only).
- `Money`, `Price`, `Ticker`, `ShareQuantity`: explicit validation with different permitted values.

## Relation to other specifications

[Domain-only lessons](../../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) demonstrate the practical benefit. [Testing scopes](../../tutorial/TESTING-STRATEGY.md) explain what an isolated test proves and what still requires integration tests.
