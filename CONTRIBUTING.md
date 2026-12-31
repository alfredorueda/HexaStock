# Contributing to HexaStock

HexaStock is a Java 25 and Spring Boot 4 learning project. Contributions should improve both the working example and a student's ability to understand it. Bug reports, clearer explanations, tests and small examples are as useful as new features.

If you are new to the project, begin with [Start Here](doc/learning/START-HERE.md) and follow one sale through the [staged tutorial](doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md). You do not need to read the entire book before fixing a typo or improving an example.

## Make a small, reviewable change

1. Check existing issues. For a substantial feature or architectural change, describe the problem in an issue before implementing it.
2. Start from `main` in your fork or an authorized contribution branch.
3. Make focused commits: one coherent improvement per commit.
4. Run the checks appropriate to the change, and describe the result in the pull request.
5. Open a pull request against `main`. The protected branch requires the build check and the repository's review rules to be satisfied.

Explain the resulting behavior and why it matters. A useful bug report includes a reproducible input, the expected result and the actual result. A useful documentation change identifies the misconception it resolves.

## Set up and verify

Use **JDK 25** and the included Maven wrapper. HexaStock is one Maven module, so run every command from the repository root. Follow the [README](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) for application startup.

1. The architecture rules (ArchUnit) only: a few seconds, no Docker.

   ```bash
   ./mvnw test -Dgroups=architecture
   ```

2. The fast tests: domain, services, mappers, provider adapters and architecture. No Docker.

   ```bash
   ./mvnw test -Dgroups=fast
   ```

3. The standard Maven suite, including the Testcontainers tests. Docker must be running.

   ```bash
   ./mvnw clean verify
   ```

CI runs the same three steps in the same order. Then it runs the [starting checks of the labs](doc/labs/LABS.md#public-checks) and one sale in Chrome ([CI configuration](CI_SETUP.md)). To run one test class, use `./mvnw test -Dtest=PortfolioTest`.

Testcontainers starts its own databases. Starting Compose separately is unnecessary for the test suite.

Surefire runs every class named `*Test` or `*Tests`, including `*IntegrationTest`. There is no Failsafe step. The `fast` tag, not the class name, marks a test that needs no Docker, no Spring Boot application context and no API keys. A small plain Spring context, as in `StockPriceCacheTest`, is fine. Add `@Tag("fast")` to a new test class only when that is true.

For a prose-only change, check links, examples and rendering. For changes to behavior, run the relevant tests locally and the full verification before merging. State any check that could not be run; do not describe an unexecuted check as successful.

## Preserve the design's responsibilities

Code is grouped by feature first (`portfolio`, `marketdata`, `identity`), with a hexagon inside each feature. `shared` holds common values and `bootstrap` wires everything. See the [architecture map](doc/architecture/ARCHITECTURE-MAP.md).

| Concern | Where it belongs | Example |
|---|---|---|
| Business invariant | Domain model: `<feature>/domain` (common values in `shared/domain`) | A sale cannot consume more shares than are held. |
| Use-case coordination | Application service: `<feature>/application/service` | Load the portfolio, obtain a quote, invoke the sale and persist results. |
| External protocol | Adapter: `<feature>/adapter/in/...` or `<feature>/adapter/out/...` | Translate JSON, JPA entities or provider responses. |
| Object assembly | `bootstrap` package (`SpringAppConfig`) | Build the use-case services and pass them their ports. Spring profiles choose the adapter. |

Domain packages use plain Java only, with no Spring or persistence frameworks. Application services may use Jakarta `@Transactional` and nothing else from a framework. Everything is one Maven module, so a dependency on a public type can compile even if a rule forbids it. The ArchUnit rules make the build fail when the tests run.

A feature uses another feature only through its public contract: `application/port/in` and `domain`. For example, `portfolio` gets prices through `GetStockPriceUseCase`.

Use existing value objects such as `Money`, `Price` and `ShareQuantity` when their semantics fit. Keep business updates behind `Portfolio`, the aggregate root. The business methods of `Holding` and `Lot` (create, buy, sell, reduce) are package-private, so only code in `portfolio.domain` can call them; `AggregateRootOnlyTest` fails the build if one becomes public. `addHolding`, `addLotFromPersistence` and the constructors that take an id are public so persistence mappers can use them. Rule 13 restricts access to the portfolio domain and its persistence adapters.

The ArchUnit rules, listed in the [architecture map](doc/architecture/ARCHITECTURE-MAP.md), check selected dependency directions, where classes live, who rebuilds a stored portfolio, and that every portfolio use case takes the signed-in `UserId` first. Passing them is useful evidence, not proof that all architectural or domain requirements are satisfied.

Adding a new feature or layer? Add its packages to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 9 and 10 already check new features automatically. Adding a business operation to the portfolio? Put the new method on `Portfolio`, keep the `Holding` and `Lot` methods it calls package-private, and add each new one to `AggregateRootOnlyTest`, which checks the methods by name. Its use case takes the `UserId` as its first parameter; rule 14 checks this.

For a change in the React application, follow the [front end's README](https://github.com/alfredorueda/HexaStock/blob/main/frontend/README.md).

## Keep requirements and implementation connected

For a behavioral change, update the relevant artifacts together:

- Describe observable examples in `doc/features/`.
- Update `doc/openapi.yaml` if the public HTTP contract changes.
- Add tests at the narrowest level that can demonstrate the behavior.
- Use `@SpecificationRef` where applicable to identify the requirement being tested.
- Explain changed behavior in the relevant chapter.

The `.feature` files are specifications; this repository does not run them through Cucumber. `@SpecificationRef` supplies traceability metadata, not an automatic assertion that the scenario is fully tested. Review the test's assertions as well as its reference.

Clearly identify whether a document describes the current implementation, one of the three labs, an optional extra exercise or a proposed extension. Keep the three course labs (`doc/labs/`) apart from the optional extra exercises (`doc/extra-exercises/`): a lab is never called an exercise, and an extra exercise is never called a lab. Fees and watchlists must not be presented as implemented baseline behavior without corresponding code and tests.

## Write for a learner

Introduce a concrete example before its architectural name. Define unfamiliar terms on first use. A chapter should have a clear goal, prerequisites and a point where the reader can stop and check their understanding.

Keep advanced trade-offs available, but move them into separate linked sections or pages when they interrupt the main learning path. Prefer short, connected explanations over repeated summaries and long inventories of patterns. Qualify performance estimates and distinguish intended guarantees from guarantees actually enforced by code.

For GitBook compatibility:

- Use relative Markdown links for book pages and images, and register new chapters in [SUMMARY.md](https://github.com/alfredorueda/HexaStock/blob/main/SUMMARY.md).
- Link source code to the corresponding path on GitHub `main`; GitBook does not publish Java source files as book pages.
- Use ordinary Markdown images so the renderer preserves their aspect ratio. Keep captions and source attribution.
- Update diagram sources together with their rendered assets. Follow the [diagram maintenance guide](doc/diagrams/README.md).
- Preserve existing entry-page paths when splitting a chapter, and update incoming section links.

Do not change license terms or remove attribution as an editorial cleanup.

## Before requesting review

- Does the change solve one identifiable problem?
- Do examples agree with the code on `main`, or explicitly state their proposed scope?
- Do tests demonstrate the changed behavior, including a relevant failure case?
- Are links and diagrams readable in the book as well as on GitHub?
- Does the PR description report the checks actually performed?

Report measured coverage or quality-gate results with their context. Avoid unsupported project-wide percentages or ratings. Clear evidence is more useful than a general claim of quality.
