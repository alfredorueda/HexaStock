# ADR-017: Organize code by feature first, hexagonal inside each feature, in one Maven module

## Status

Accepted. Supersedes [ADR-006](ADR-006-multi-module-maven-build.md). Supersedes in part [ADR-003](ADR-003-adopt-hexagonal-architecture.md) (how the boundaries are enforced) and [ADR-010](ADR-010-archunit-architecture-fitness-tests.md) (which rules exist). Hexagonal Architecture itself (ADR-003) stays.

## Context

Until this decision, HexaStock had seven Maven modules, one per technical layer: `domain`, `application`, `adapters-inbound-rest`, `adapters-outbound-persistence-jpa`, `adapters-outbound-persistence-mongodb`, `adapters-outbound-market` and `bootstrap`.

That layout had two problems for students:

* The first thing you saw was **technology**, not **business**. To follow one feature, such as selling stocks, you had to open five modules.
* Students arrive from the Internet Applications Laboratory course (IAL in English, LAI in Catalan), where projects are organized **by feature first** (with layers inside each feature). Seven technical modules hid that the same first-level idea still applies.

The build was also heavier than needed: sibling modules had to be installed before running the application, and test helpers were shared through a test JAR.

## Decision

1. **One Maven module.** A single `pom.xml` with `src/main/java`, `src/main/resources`, `src/test/java` and `src/test/resources`. The artifact is an executable Spring Boot **JAR** (`target/hexastock-0.0.1-SNAPSHOT.jar`).
2. **Features first.** The first package level below `io.github.alfredorueda.hexastock` names business capabilities:
   * `portfolio`: portfolios, cash, buying and selling, history and performance. They share the `Portfolio` aggregate and its consistency rules, so they stay together.
   * `marketdata`: stock quotes from external providers.
   * `shared`: common types and handlers (`Money`, `Price`, `ShareQuantity`, `Ticker`, their exceptions, the `@RetryOnWriteConflict` marker and the HTTP mapping of their errors).
   * `bootstrap`: the composition root (`SpringAppConfig`, the retry aspect).
3. **Hexagonal inside each feature.** Each feature has `domain`, `application.port.in`, `application.port.out`, `application.service` and `adapter.in.web` / `adapter.out.*`. No empty layers are created for symmetry.
4. **Features meet through public contracts.** A feature may use another feature only through its `application.port.in` and `domain` packages, and only from its application layer. Today this means `portfolio` asks for prices through `marketdata.application.port.in.GetStockPriceUseCase`. It can use market data’s input ports and domain types. It cannot depend on that feature’s service implementations, output ports or adapters. `marketdata` never depends on `portfolio`.
5. **ArchUnit is the guard.** Fourteen numbered rules (including the user parameter check added with ADR-019), plus 6b and 11b, check the layers inside each feature, the borders between features, cycles, package coverage, and who may rebuild a stored portfolio (rule 13). Rule 6b keeps the outbound adapters apart (JPA never uses MongoDB), as the old Maven modules did. They run in CI as their own step. See [the architecture map](../ARCHITECTURE-MAP.md).

> **Update (ADR-019):** There is a third feature, `identity` (users and sessions), and `shared` also holds `UserId`. `portfolio` also uses `GetClosingPricesUseCase`. Rule 14 checks that every portfolio use case takes the user first, so there are fourteen numbered rules. See [ADR-019](ADR-019-users-in-their-own-feature.md).

We named the inbound adapter package `adapter.in.web` (not `rest`) so that it lines up with the `web` layer students know from IAL.

## Alternatives considered

* **Keep seven technical modules.** Compile-time isolation, but the business is invisible at the top level and the build is slower. Rejected for the reasons above.
* **One Maven module per feature.** Isolation between features at compile time, but it brings back the reactor, inter-module dependencies and install steps for only two features. Can be revisited if the application grows.
* **A `portfolio`-side adapter that wraps market data.** A portfolio-owned port plus an adapter translating to `GetStockPriceUseCase` would add a layer with no translation to do today. Not introduced; the use case is the contract.
* **Spring Modulith.** Useful for larger modular monoliths, but adds a framework to learn. ArchUnit rules are explicit and readable.

## Consequences

**Positive:**

* One feature lives in one folder. Students can read the sale from the controller to the database without switching modules.
* Simple commands: `./mvnw test -Dgroups=fast` (no Docker), `./mvnw verify` (standard suite, lab checks run separately). No install step.
* The step from IAL to Information Systems Design (ISD in English, DSI in Catalan and Spanish) is small and clear: same feature-first top level, hexagon instead of layers inside. See [From IAL to ISD](../LAI-TO-DSI.md).

**Negative:**

* All code shares one classpath. A domain field typed with a public Spring class on the classpath **still compiles**. ArchUnit detects this bytecode dependency when the tests run. An unused import alone leaves no such dependency.
* ArchUnit checks compiled dependencies. It can miss a class loaded by name through reflection or the source of a constant that `javac` inlined.
* Rules 9 and 10 recognize features by their layers, so a new feature is checked automatically. Rule 12 and `ArchitectureCoverageTest` list the known layers: a new feature must be added there on purpose. They fail if a class lives in an unknown package or an expected layer becomes empty, so a rename cannot silently switch a rule off.

## Repository evidence

* `pom.xml`: single module, `<artifactId>hexastock</artifactId>`, jar packaging.
* `src/main/java/io/github/alfredorueda/hexastock/{portfolio,marketdata,identity,shared,bootstrap}`.
* `src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java`: the rules.
* `ArchitectureRulesCatchViolationsTest` and `architecture/forbidden/`: deliberately broken classes (test tree only) that prove most of the rules fail.
* `.github/workflows/build.yml`: "Architecture rules" step.

## Relation to other specifications

Behavior (Gherkin features, OpenAPI) does not change. Only the location of the code changes. Diagrams: [feature-first overview](../diagrams/feature-first-overview.puml) and [hexagon inside a feature](../diagrams/hexagon-inside-a-feature.puml).
