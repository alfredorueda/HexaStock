# ADR-018: Use Java 25 and Spring Boot 4

## Status

Accepted. Supersedes [ADR-001](ADR-001-use-java-21-as-baseline-runtime.md) and [ADR-002](ADR-002-use-spring-boot-3-as-application-framework.md).

## Context

HexaStock ran on Java 21 and Spring Boot 3.5.0. Java 25 is the current long-term-support release, and the project of the Internet Applications Laboratory course (IAL in English, LAI in Catalan) already uses Java 25 with Spring Boot 4.1. Students should not switch back to an older platform when they move from IAL to Information Systems Design (ISD in English, DSI in Catalan and Spanish).

## Decision

* **Java 25** (`<java.version>25</java.version>`, Temurin 25 in CI).
* **Spring Boot 4.2.1** (Spring Framework 7.1, Hibernate 7.4, Jackson 3, JUnit 6).
* **Maven 3.9.16** through the Maven wrapper 3.3.4.

We do not add new Java features just to show them. Clarity for students comes first.

## What had to change

| Area | Change |
|---|---|
| Starters | `spring-boot-starter-webmvc` (was `-web`), `spring-boot-starter-aspectj` (was `-aop`). Each test slice has its own starter: `-webmvc-test`, `-data-jpa-test`, `-data-mongodb-test`. |
| Retries | Spring Retry is no longer managed by Boot. `RetryOnWriteConflictAspect` now uses the retry support built into Spring Framework (`org.springframework.core.retry`). Same policy: total attempts from the annotation, 50 ms delay, last exception rethrown. Since December 2026 a MongoDB write conflict that outlasts the attempts becomes a `ConcurrencyFailureException`, and the API answers 409. |
| JSON | Jackson 3 (`tools.jackson`). Three Jackson 2 behaviors are kept on purpose so the API does not change: fields in declaration order; a missing or null quantity is read as 0, so the domain answers `400 Invalid Quantity`; and extra content after the request body is ignored (Jackson 3 would answer `400`). |
| Errors | Spring Framework 7 no longer writes `"type": "about:blank"` in problem responses. RFC 9457 says a missing `type` means `about:blank`, so clients see the same meaning. Status, title and detail are unchanged. |
| MongoDB | `spring.mongodb.uri` replaces `spring.data.mongodb.uri`. |
| Profiles | Auto-configuration class names used by the `jpa` and `mongodb` profiles changed. Boot ignores unknown names silently, so `AutoConfigurationExclusionsTest` checks that each name exists. |
| Tests | Testcontainers 2 (new artifact and package names; the Mongo container asks for a replica set explicitly), REST Assured 6.3, WireMock 3.13, ArchUnit 1.5.1, JaCoCo 0.8.16. Mockito's agent is loaded at JVM start (`-javaagent` in the Surefire `argLine`): since JDK 21 the JVM warns when Mockito attaches itself at runtime, and [JEP 451](https://openjdk.org/jeps/451) prepares for a future default that disallows dynamic agent loading. |

## Alternatives considered

* **Stay on Java 21 / Boot 3.5.** Works today, but students would meet an older platform in ISD than in IAL.
* **Start with Spring Boot 4.2.** It was very new, and 4.1 matched the IAL project. We started with 4.1.3 and left 4.2 for a small, separate step (see Consequences).

## Consequences

* Students use the same JDK in IAL and ISD.
* The upgrade was done in separate commits (wrapper, Boot 4.1.3 on Java 21, then Java 25) and checked with the full test suite at each step (300 tests at the time; the suite has grown since). Apart from the rules replaced by ADR-017, the same tests ran before and after.
* In December 2026 the project moved from Spring Boot 4.1.3 to 4.2.1 with no code change; HexaStock uses none of the APIs that 4.2 removes or deprecates, such as `RestTemplate`. IAL uses Spring Boot 4.1; the two courses share Java 25 and the Spring Boot 4 generation.
* Contributors need JDK 25 locally. Docker is needed for the full `./mvnw verify` and for the database of the running application; the fast tests do not need it.

## Repository evidence

* `pom.xml`: `spring-boot-starter-parent` 4.2.1, `java.version` 25, springdoc-openapi 3.3.0.
* `.github/workflows/build.yml`: `java-version: '25'`.
* `src/main/resources/application.properties`: the four Jackson settings, with comments. Three keep the behavior of Jackson 2; the fourth refuses a number of shares with decimals. `PortfolioRestControllerTest` checks the last three.
* `RetryOnWriteConflictAspect`, `RetryOnWriteConflictAspectTest`, `AutoConfigurationExclusionsTest`, `PortfolioRestControllerTest#returns400WhenQuantityIsMissing`.

## Relation to other specifications

The OpenAPI contract and Gherkin behavior stay the same, except that problem responses omit the default `type` member (same meaning under RFC 9457).
