# Contributing to HexaStock

> **You are on the layered teaching branch.** This guide describes `main`, the hexagonal version, where the book and most contributions go. The whole section [Preserve the design's responsibilities](#preserve-the-designs-responsibilities) is `main`'s: its package table, its framework limits and its ArchUnit rule numbers. For this branch, read [TEACHING-BRANCH.md](TEACHING-BRANCH.md) for the `web`, `application`, `domain` and `persistence` layers, and the note at the end of that section for the rules. A fix to the layered code itself goes in a pull request against `teaching/lai-to-dsi-layered`; CI checks those pull requests too.

HexaStock is a Java 25 and Spring Boot 4 learning project. Contributions should improve both the working example and a student's ability to understand it. Bug reports, clearer explanations, tests and small exercises are as useful as new features.

If you are new to the project, begin with [Start Here](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/START-HERE.md) and follow one sale through the [staged tutorial](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md). You do not need to read the entire book before fixing a typo or improving an example.

## Make a small, reviewable change

1. Check existing issues. For a substantial feature or architectural change, describe the problem in an issue before implementing it.
2. Start from `main` in your fork or an authorized contribution branch.
3. Make focused commits: one coherent improvement per commit.
4. Run the checks appropriate to the change, and describe the result in the pull request.
5. Open a pull request against `main`. The protected branch requires the build check and the repository's review rules to be satisfied.

Explain the resulting behavior and why it matters. A useful bug report includes a reproducible input, the expected result and the actual result. A useful documentation change identifies the misconception it resolves.

## Set up and verify

Use **JDK 25** and the included Maven wrapper. HexaStock is one Maven module, so run every command from the repository root. Follow the [README](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) for application startup.

```bash
# 1. Architecture rules (ArchUnit) only: a few seconds, no Docker
./mvnw test -Dgroups=architecture

# 2. Fast tests: domain, services, persistence mapping, price providers, architecture. No Docker
./mvnw test -Dgroups=fast

# 3. Everything, including Testcontainers tests. Docker must be running
./mvnw clean verify
```

CI runs the same three steps in the same order. To run one test class, use `./mvnw test -Dtest=PortfolioTest`.

Testcontainers starts its own databases. Starting Compose separately is unnecessary for the test suite.

Surefire runs every class named `*Test` or `*Tests`, including `*IntegrationTest`. There is no Failsafe step. The `fast` tag, not the class name, marks a test that needs no Docker, no Spring Boot application context and no API keys. A small plain Spring context, as in `StockPriceCacheTest`, is fine. Add `@Tag("fast")` to a new test class only when that is true.

For a prose-only change, check links, examples and rendering. For changes to behavior, run the relevant tests locally and the full verification before merging. State any check that could not be run; do not describe an unexecuted check as successful.

## Preserve the design's responsibilities

Code is grouped by feature first (`portfolio`, `marketdata`), with a hexagon inside each feature. `shared` holds common values and `bootstrap` wires everything. See the [architecture map](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/ARCHITECTURE-MAP.md).

| Concern | Where it belongs | Example |
|---|---|---|
| Business invariant | Domain model: `<feature>/domain` (common values in `shared/domain`) | A sale cannot consume more shares than are held. |
| Use-case coordination | Application service: `<feature>/application/service` | Load the portfolio, obtain a quote, invoke the sale and persist results. |
| External protocol | Adapter: `<feature>/adapter/in/...` or `<feature>/adapter/out/...` | Translate JSON, JPA entities or provider responses. |
| Object assembly | `bootstrap` package (`SpringAppConfig`) | Build the use-case services and pass them their ports. Spring profiles choose the adapter. |

Domain packages use plain Java only, with no Spring or persistence frameworks. Application services may use Jakarta `@Transactional` and nothing else from a framework. Everything is one Maven module, so a wrong import still compiles. The ArchUnit rules make the build fail when the tests run.

A feature uses another feature only through its public contract: `application/port/in` and `domain`. For example, `portfolio` gets prices through `GetStockPriceUseCase`.

Use existing value objects such as `Money`, `Price` and `ShareQuantity` when their semantics fit. Keep business updates behind `Portfolio`, the aggregate root. Some current methods expose mutable children, so encapsulation is a design responsibility as well as a property to review; it is not guaranteed by returning an unmodifiable collection alone.

The ArchUnit rules, listed in the [architecture map](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/ARCHITECTURE-MAP.md), check selected dependency directions and where classes live. Passing them is useful evidence, not proof that all architectural or domain requirements are satisfied.

Adding a new feature or layer? Add its packages to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 9 and 10 already check new features automatically.

> **On the layered teaching branch** the rules are different. The domain entities may use JPA mapping annotations, each service is a Spring `@Service` with Spring's `@Transactional`, and a feature uses another feature through its `application` and `domain` packages (for example, `portfolio` gets prices through `StockPriceService`). The rules live in a class with the same name, `ArchitectureRules`, but they are numbered differently. Adding a new feature or layer on this branch? Add its packages to rule 16's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 12, 13 and 15 already check new features automatically.

## Keep requirements and implementation connected

For a behavioral change, update the relevant artifacts together:

- Describe observable examples in `doc/features/`.
- Update `doc/openapi.yaml` if the public HTTP contract changes.
- Add tests at the narrowest level that can demonstrate the behavior.
- Use `@SpecificationRef` where applicable to identify the requirement being tested.
- Explain changed behavior in the relevant chapter.

The `.feature` files are specifications; this repository does not run them through Cucumber. `@SpecificationRef` supplies traceability metadata, not an automatic assertion that the scenario is fully tested. Review the test's assertions as well as its reference.

Clearly identify whether a document describes the current implementation, a proposed extension or an exercise. Settlement, fees and watchlists must not be presented as implemented baseline behavior without corresponding code and tests.

## Write for a learner

Introduce a concrete example before its architectural name. Define unfamiliar terms on first use. A chapter should have a clear goal, prerequisites and a point where the reader can stop and check their understanding.

Keep advanced trade-offs available, but move them into separate linked sections or pages when they interrupt the main learning path. Prefer short, connected explanations over repeated summaries and long inventories of patterns. Qualify performance estimates and distinguish intended guarantees from guarantees actually enforced by code.

For GitBook compatibility:

- Use relative Markdown links for book pages and images, and register new chapters in [SUMMARY.md](https://github.com/alfredorueda/HexaStock/blob/main/SUMMARY.md).
- Link source code to the corresponding path on GitHub `main`; GitBook does not publish Java source files as book pages.
- Use ordinary Markdown images so the renderer preserves their aspect ratio. Keep captions and source attribution.
- Update diagram sources together with their rendered assets. Follow the [diagram maintenance guide](https://github.com/alfredorueda/HexaStock/blob/main/doc/diagrams/README.md).
- Preserve existing entry-page paths when splitting a chapter, and update incoming section links.

Do not change license terms or remove attribution as an editorial cleanup.

## Before requesting review

- Does the change solve one identifiable problem?
- Do examples agree with the code on `main`, or explicitly state their proposed scope?
- Do tests demonstrate the changed behavior, including a relevant failure case?
- Are links and diagrams readable in the book as well as on GitHub?
- Does the PR description report the checks actually performed?

Report measured coverage or quality-gate results with their context. Avoid unsupported project-wide percentages or ratings. Clear evidence is more useful than a general claim of quality.
