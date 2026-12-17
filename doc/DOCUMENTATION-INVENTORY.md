# Documentation inventory (issue #50)

This page records what happened to every Markdown file in the repository during the feature-first refactor (issue #50). Use it to review the change, or to find a page that still needs attention. Every page listed here was read against the new code. Presentation decks are outside the book and are not listed. Links to files that are not book pages open on GitHub.

## What each disposition means

| Disposition | Meaning |
|---|---|
| Updated | Changed so that it matches the feature-first code, Java 25 and Spring Boot 4. |
| New | Added during issue #50. |
| Checked, no change needed | Read against the new code; nothing in it was out of date. |
| Superseded, kept as history | An architecture decision that no longer holds. Its status line points to the decision that replaced it; the original text stays. |

| Disposition | Files |
|---|---:|
| Updated | 94 |
| New | 12 |
| Checked, no change needed | 30 |
| Superseded, kept as history | 3 |
| **Total** | **139** |

## The core learning path, before and after

The core path is the route a student follows first: the book home, the first steps, the sell use case in nine stages, and the architecture map. Issue #50 added two pages to it: [From LAI to DSI](architecture/LAI-TO-DSI.md) and the lesson [Let the build guard the boundaries](learning/LESSON-GUARD-THE-BOUNDARIES.md). Words are counted outside code blocks.

| Page | Words before | Words after | Pictures before | Pictures after |
|---|---:|---:|---:|---:|
| [BOOK-HOME.md](BOOK-HOME.md) | 850 | 632 | 1 | 1 |
| [START-HERE.md](learning/START-HERE.md) | 811 | 650 | 0 | 0 |
| [LAI-TO-DSI.md](architecture/LAI-TO-DSI.md) | — | 411 | — | 1 |
| [LESSON-GUARD-THE-BOUNDARIES.md](learning/LESSON-GUARD-THE-BOUNDARIES.md) | — | 487 | — | 1 |
| [SELL-STOCK-TUTORIAL.md](tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) | 610 | 393 | 0 | 0 |
| [SELL-STOCK-01-BEHAVIOUR.md](tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) | 421 | 365 | 0 | 0 |
| [SELL-STOCK-02-DOMAIN-TEST.md](tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) | 526 | 518 | 1 | 1 |
| [SELL-STOCK-03-FIFO.md](tutorial/sellStocks/SELL-STOCK-03-FIFO.md) | 539 | 422 | 1 | 1 |
| [SELL-STOCK-04-HTTP-AND-PORTS.md](tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | 620 | 540 | 3 | 3 |
| [SELL-STOCK-05-ORCHESTRATION.md](tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md) | 559 | 479 | 2 | 2 |
| [SELL-STOCK-06-PERSISTENCE.md](tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md) | 618 | 468 | 1 | 1 |
| [SELL-STOCK-07-CONSISTENCY.md](tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) | 642 | 499 | 0 | 0 |
| [SELL-STOCK-08-ERRORS.md](tutorial/sellStocks/SELL-STOCK-08-ERRORS.md) | 681 | 606 | 3 | 3 |
| [SELL-STOCK-09-VERIFICATION.md](tutorial/sellStocks/SELL-STOCK-09-VERIFICATION.md) | 654 | 539 | 0 | 0 |
| [ARCHITECTURE-MAP.md](architecture/ARCHITECTURE-MAP.md) | 631 | 750 | 1 | 2 |
| **Total** | **8,162** | **7,759** | **13** | **16** |

The path is 5% shorter in words and has +3 pictures, although it now has two more pages. Ideas that several pages used to explain, such as how to run the fast tests or why a wrong import still compiles, now have one home page; the other pages give one sentence and a link. Advanced material (concurrency, reporting at scale, the domain review, specification-driven development) stays outside the core path, in the book sections after it.

## Every Markdown file

### Repository root

| File | Audience | Disposition |
|---|---|---|
| [`CI_DEMO_SCRIPT.md`](../CI_DEMO_SCRIPT.md) | Instructors | Updated |
| [`CI_DISCIPLINE_WALKTHROUGH.md`](../CI_DISCIPLINE_WALKTHROUGH.md) | Students | Updated |
| [`CI_SETUP.md`](../CI_SETUP.md) | Students (optional) | Updated |
| [`CONTRIBUTING.md`](../CONTRIBUTING.md) | Students | Updated |
| [`README.md`](https://github.com/alfredorueda/HexaStock/blob/main/README.md) | Students | Updated |
| [`SUMMARY.md`](https://github.com/alfredorueda/HexaStock/blob/main/SUMMARY.md) | Students | Updated |

### Sell Stocks kata (self-paced exercises)

| File | Audience | Disposition |
|---|---|---|
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.agents/skills/implement-sell-stocks/references/review-checklist.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.agents/skills/implement-sell-stocks/references/review-checklist.md) | Tooling | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.agents/skills/implement-sell-stocks/SKILL.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.agents/skills/implement-sell-stocks/SKILL.md) | Tooling | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/conformance-reviewer.agent.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/conformance-reviewer.agent.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/domain-implementer.agent.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/domain-implementer.agent.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/specification-planner.agent.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/agents/specification-planner.agent.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/copilot-instructions.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/copilot-instructions.md) | Tooling | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/instructions/domain.instructions.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/instructions/domain.instructions.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/instructions/tests.instructions.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/instructions/tests.instructions.md) | Tooling | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/create-plan.prompt.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/create-plan.prompt.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/implement-approved-plan.prompt.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/implement-approved-plan.prompt.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/verify-conformance.prompt.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/.github/prompts/verify-conformance.prompt.md) | Tooling | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/AGENTS.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/AGENTS.md) | Tooling | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/docs/spec/sell-stocks-spec.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/docs/spec/sell-stocks-spec.md) | Students | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/evidence/session-notes.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/evidence/session-notes.md) | Students (optional) | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/plan.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/plan.md) | Students (optional) | Checked, no change needed |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/README.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/exercise-3-copilot-workspace/README.md) | Students (optional) | Updated |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-1.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-1.md) | Students | New |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-2.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-2.md) | Students | New |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-3.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-3.md) | Students | New |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-4.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/exercise-4.md) | Students | New |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/source/README.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/source/README.md) | Instructors | New |
| [`sell-stocks-domain-kata/docs/self-paced-assignments/spec/sell-stocks-spec.md`](https://github.com/alfredorueda/HexaStock/blob/main/sell-stocks-domain-kata/docs/self-paced-assignments/spec/sell-stocks-spec.md) | Students (optional) | Checked, no change needed |
| [`sell-stocks-domain-kata/README.md`](../sell-stocks-domain-kata/README.md) | Students | New |

### doc

| File | Audience | Disposition |
|---|---|---|
| [`doc/ACKNOWLEDGEMENTS.md`](ACKNOWLEDGEMENTS.md) | Reference | Checked, no change needed |
| [`doc/BOOK-HOME.md`](BOOK-HOME.md) | Students | Updated |
| [`doc/DDD Portfolio and Transactions.md`](DDD%20Portfolio%20and%20Transactions.md) | Students | Updated |
| [`doc/DOCUMENTATION-INVENTORY.md`](DOCUMENTATION-INVENTORY.md) | Instructors | New |
| [`doc/mongodb-adapter-optimistic-write-and-retry.md`](mongodb-adapter-optimistic-write-and-retry.md) | Reference | Updated |
| [`doc/Remove Lots with Zero Remaining Quantity from Portfolio Aggregate.md`](Remove%20Lots%20with%20Zero%20Remaining%20Quantity%20from%20Portfolio%20Aggregate.md) | Students | Checked, no change needed |
| [`doc/stock-portfolio-api-specification.md`](stock-portfolio-api-specification.md) | Reference | Updated |

### doc/api

| File | Audience | Disposition |
|---|---|---|
| [`doc/api/BEHAVIOUR-AND-EXTENSIONS.md`](api/BEHAVIOUR-AND-EXTENSIONS.md) | Students | Updated |
| [`doc/api/ERRORS.md`](api/ERRORS.md) | Reference | Updated |
| [`doc/api/US-01-CREATE-PORTFOLIO.md`](api/US-01-CREATE-PORTFOLIO.md) | Reference | Updated |
| [`doc/api/US-02-GET-PORTFOLIO.md`](api/US-02-GET-PORTFOLIO.md) | Students | Updated |
| [`doc/api/US-03-LIST-PORTFOLIOS.md`](api/US-03-LIST-PORTFOLIOS.md) | Reference | Updated |
| [`doc/api/US-04-DEPOSIT-FUNDS.md`](api/US-04-DEPOSIT-FUNDS.md) | Reference | Checked, no change needed |
| [`doc/api/US-05-WITHDRAW-FUNDS.md`](api/US-05-WITHDRAW-FUNDS.md) | Reference | Checked, no change needed |
| [`doc/api/US-06-BUY-STOCKS.md`](api/US-06-BUY-STOCKS.md) | Students | Updated |
| [`doc/api/US-07-SELL-STOCKS.md`](api/US-07-SELL-STOCKS.md) | Students | Updated |
| [`doc/api/US-08-GET-TRANSACTION-HISTORY.md`](api/US-08-GET-TRANSACTION-HISTORY.md) | Reference | Updated |
| [`doc/api/US-09-GET-HOLDINGS-PERFORMANCE.md`](api/US-09-GET-HOLDINGS-PERFORMANCE.md) | Reference | Updated |
| [`doc/api/US-10-GET-STOCK-PRICE.md`](api/US-10-GET-STOCK-PRICE.md) | Reference | Checked, no change needed |

### doc/architecture

| File | Audience | Disposition |
|---|---|---|
| [`doc/architecture/ARCHITECTURE-MAP.md`](architecture/ARCHITECTURE-MAP.md) | Students | Updated |
| [`doc/architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM-EXECUTIVE-SUMMARY.md`](architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM-EXECUTIVE-SUMMARY.md) | Instructors | Updated |
| [`doc/architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM.md`](architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM.md) | Instructors | Updated |
| [`doc/architecture/DDD-HEXAGONAL-ONION-CLEAN-COMPARATIVE-STUDY.md`](architecture/DDD-HEXAGONAL-ONION-CLEAN-COMPARATIVE-STUDY.md) | Students | Updated |
| [`doc/architecture/LAI-TO-DSI.md`](architecture/LAI-TO-DSI.md) | Students | New |
| [`doc/architecture/RUNTIME-AND-VERIFICATION.md`](architecture/RUNTIME-AND-VERIFICATION.md) | Reference | Updated |
| [`doc/architecture/TECHNICAL-ARCHITECTURE-SPECIFICATION.md`](architecture/TECHNICAL-ARCHITECTURE-SPECIFICATION.md) | Reference | Updated |

### doc/architecture/adr

| File | Audience | Disposition |
|---|---|---|
| [`doc/architecture/adr/ADR-001-use-java-21-as-baseline-runtime.md`](architecture/adr/ADR-001-use-java-21-as-baseline-runtime.md) | Reference | Superseded, kept as history |
| [`doc/architecture/adr/ADR-002-use-spring-boot-3-as-application-framework.md`](architecture/adr/ADR-002-use-spring-boot-3-as-application-framework.md) | Reference | Superseded, kept as history |
| [`doc/architecture/adr/ADR-003-adopt-hexagonal-architecture.md`](architecture/adr/ADR-003-adopt-hexagonal-architecture.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-004-rich-domain-model-with-ddd.md`](architecture/adr/ADR-004-rich-domain-model-with-ddd.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-005-rest-api-with-rfc7807-errors.md`](architecture/adr/ADR-005-rest-api-with-rfc7807-errors.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-006-multi-module-maven-build.md`](architecture/adr/ADR-006-multi-module-maven-build.md) | Reference | Superseded, kept as history |
| [`doc/architecture/adr/ADR-007-domain-module-zero-framework-dependencies.md`](architecture/adr/ADR-007-domain-module-zero-framework-dependencies.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-008-mysql-jpa-with-domain-persistence-mapping.md`](architecture/adr/ADR-008-mysql-jpa-with-domain-persistence-mapping.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-009-testcontainers-for-integration-tests.md`](architecture/adr/ADR-009-testcontainers-for-integration-tests.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-010-archunit-architecture-fitness-tests.md`](architecture/adr/ADR-010-archunit-architecture-fitness-tests.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-011-fifo-lot-accounting-for-stock-sales.md`](architecture/adr/ADR-011-fifo-lot-accounting-for-stock-sales.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-012-pessimistic-locking-for-aggregate-consistency.md`](architecture/adr/ADR-012-pessimistic-locking-for-aggregate-consistency.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-013-cache-stock-prices-with-caffeine.md`](architecture/adr/ADR-013-cache-stock-prices-with-caffeine.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-014-specification-ref-traceability-annotation.md`](architecture/adr/ADR-014-specification-ref-traceability-annotation.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-015-explicit-bean-wiring-via-configuration.md`](architecture/adr/ADR-015-explicit-bean-wiring-via-configuration.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md`](architecture/adr/ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md) | Reference | Updated |
| [`doc/architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md`](architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md) | Reference | New |
| [`doc/architecture/adr/ADR-018-java-25-and-spring-boot-4.md`](architecture/adr/ADR-018-java-25-and-spring-boot-4.md) | Reference | New |
| [`doc/architecture/adr/README.md`](architecture/adr/README.md) | Reference | Updated |

### doc/architecture/aggregates

| File | Audience | Disposition |
|---|---|---|
| [`doc/architecture/aggregates/01-CONSISTENCY-BOUNDARY.md`](architecture/aggregates/01-CONSISTENCY-BOUNDARY.md) | Students | Updated |
| [`doc/architecture/aggregates/02-HISTORY-AND-SCALE.md`](architecture/aggregates/02-HISTORY-AND-SCALE.md) | Students (optional) | Updated |
| [`doc/architecture/aggregates/03-ALTERNATIVES.md`](architecture/aggregates/03-ALTERNATIVES.md) | Students (optional) | Checked, no change needed |

### doc/demo

| File | Audience | Disposition |
|---|---|---|
| [`doc/demo/Agenda.md`](demo/Agenda.md) | Instructors | Updated |
| [`doc/demo/DemoScript.MD`](https://github.com/alfredorueda/HexaStock/blob/main/doc/demo/DemoScript.MD) | Instructors | Updated |

### doc/diagrams

| File | Audience | Disposition |
|---|---|---|
| [`doc/diagrams/README.md`](diagrams/README.md) | Tooling | Checked, no change needed |

### doc/domain-review

| File | Audience | Disposition |
|---|---|---|
| [`doc/domain-review/01-INVARIANTS-AND-LIMITS.md`](domain-review/01-INVARIANTS-AND-LIMITS.md) | Students | Updated |
| [`doc/domain-review/02-MODEL-ALTERNATIVES.md`](domain-review/02-MODEL-ALTERNATIVES.md) | Students (optional) | Checked, no change needed |
| [`doc/domain-review/AGGREGATE-SIZE-GUIDELINES.md`](domain-review/AGGREGATE-SIZE-GUIDELINES.md) | Students (optional) | Checked, no change needed |
| [`doc/domain-review/DDD-REVIEW-PERSONAL-INVESTMENT-PORTFOLIO.md`](domain-review/DDD-REVIEW-PERSONAL-INVESTMENT-PORTFOLIO.md) | Students (optional) | Updated |
| [`doc/domain-review/domain-model-constructive-strategy-review.md`](domain-review/domain-model-constructive-strategy-review.md) | Students (optional) | Updated |

### doc/learning

| File | Audience | Disposition |
|---|---|---|
| [`doc/learning/LESSON-GUARD-THE-BOUNDARIES.md`](learning/LESSON-GUARD-THE-BOUNDARIES.md) | Students | New |
| [`doc/learning/START-HERE.md`](learning/START-HERE.md) | Students | Updated |

### doc/legal

| File | Audience | Disposition |
|---|---|---|
| [`doc/legal/BOOK-LICENSE.md`](legal/BOOK-LICENSE.md) | Legal | Checked, no change needed |
| [`doc/legal/LICENSE.md`](legal/LICENSE.md) | Legal | Checked, no change needed |

### doc/tutorial

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md`](tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md) | Students | Updated |
| [`doc/tutorial/DDD-Hexagonal-exercise.md`](tutorial/DDD-Hexagonal-exercise.md) | Students | Updated |
| [`doc/tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md`](tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md) | Students | Updated |
| [`doc/tutorial/README.md`](tutorial/README.md) | Students (optional) | Updated |
| [`doc/tutorial/TESTING-STRATEGY.md`](tutorial/TESTING-STRATEGY.md) | Students | Updated |

### doc/tutorial/concurrency

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/concurrency/JPA-LOCKING.md`](tutorial/concurrency/JPA-LOCKING.md) | Students | Updated |
| [`doc/tutorial/concurrency/MONGODB-RETRIES.md`](tutorial/concurrency/MONGODB-RETRIES.md) | Students | Updated |

### doc/tutorial/dependencyInversion

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/dependencyInversion/WIRING-AND-TESTING.md`](tutorial/dependencyInversion/WIRING-AND-TESTING.md) | Students | Updated |

### doc/tutorial/portfolioReporting

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/portfolioReporting/01-CURRENT-CALCULATION.md`](tutorial/portfolioReporting/01-CURRENT-CALCULATION.md) | Students | Updated |
| [`doc/tutorial/portfolioReporting/02-MEASUREMENT.md`](tutorial/portfolioReporting/02-MEASUREMENT.md) | Students (optional) | Checked, no change needed |
| [`doc/tutorial/portfolioReporting/03-QUERY-ALTERNATIVES.md`](tutorial/portfolioReporting/03-QUERY-ALTERNATIVES.md) | Students (optional) | Updated |
| [`doc/tutorial/portfolioReporting/04-SNAPSHOTS.md`](tutorial/portfolioReporting/04-SNAPSHOTS.md) | Students (optional) | Updated |
| [`doc/tutorial/portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md`](tutorial/portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md) | Students (optional) | Updated |

### doc/tutorial/richVsAnemicDomainModel

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/richVsAnemicDomainModel/01-CURRENT-MODEL.md`](tutorial/richVsAnemicDomainModel/01-CURRENT-MODEL.md) | Students | Updated |
| [`doc/tutorial/richVsAnemicDomainModel/02-RULE-DRIFT.md`](tutorial/richVsAnemicDomainModel/02-RULE-DRIFT.md) | Students | Checked, no change needed |
| [`doc/tutorial/richVsAnemicDomainModel/03-SETTLEMENT-EXERCISE.md`](tutorial/richVsAnemicDomainModel/03-SETTLEMENT-EXERCISE.md) | Students (optional) | Updated |
| [`doc/tutorial/richVsAnemicDomainModel/04-VERIFICATION.md`](tutorial/richVsAnemicDomainModel/04-VERIFICATION.md) | Students (optional) | Updated |
| [`doc/tutorial/richVsAnemicDomainModel/RICH_VS_ANEMIC_DOMAIN_MODEL_TUTORIAL.md`](tutorial/richVsAnemicDomainModel/RICH_VS_ANEMIC_DOMAIN_MODEL_TUTORIAL.md) | Students (optional) | Checked, no change needed |

### doc/tutorial/sellStocks

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/sellStocks/diagrams/hexastock-hexagonal-architecture-mermaid.md`](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/hexastock-hexagonal-architecture-mermaid.md) | Students (optional) | Updated |
| [`doc/tutorial/sellStocks/diagrams/README.md`](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/README.md) | Instructors | Updated |
| [`doc/tutorial/sellStocks/HEXAGONAL-ARCHITECTURE-REFERENCE-DIAGRAMS.md`](tutorial/sellStocks/HEXAGONAL-ARCHITECTURE-REFERENCE-DIAGRAMS.md) | Reference | Updated |
| [`doc/tutorial/sellStocks/HEXASTOCK-PROJECT-OVERVIEW.md`](tutorial/sellStocks/HEXASTOCK-PROJECT-OVERVIEW.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md`](tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md`](tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-03-FIFO.md`](tutorial/sellStocks/SELL-STOCK-03-FIFO.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md`](tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md`](tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md`](tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md`](tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-08-ERRORS.md`](tutorial/sellStocks/SELL-STOCK-08-ERRORS.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-09-VERIFICATION.md`](tutorial/sellStocks/SELL-STOCK-09-VERIFICATION.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md`](tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-EXERCISES.md`](tutorial/sellStocks/SELL-STOCK-EXERCISES.md) | Students | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-REFERENCE.md`](tutorial/sellStocks/SELL-STOCK-REFERENCE.md) | Reference | Updated |
| [`doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md`](tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) | Students | Updated |
| [`doc/tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md`](tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) | Students | Updated |

### doc/tutorial/specificationDrivenAI

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/specificationDrivenAI/01-SPECIFY-A-SMALL-CHANGE.md`](tutorial/specificationDrivenAI/01-SPECIFY-A-SMALL-CHANGE.md) | Students (optional) | Checked, no change needed |
| [`doc/tutorial/specificationDrivenAI/02-RECONCILE-SPECIFICATIONS.md`](tutorial/specificationDrivenAI/02-RECONCILE-SPECIFICATIONS.md) | Students (optional) | Updated |
| [`doc/tutorial/specificationDrivenAI/03-EVOLVE-AND-EVALUATE.md`](tutorial/specificationDrivenAI/03-EVOLVE-AND-EVALUATE.md) | Students (optional) | Checked, no change needed |
| [`doc/tutorial/specificationDrivenAI/SPECIFICATION-DRIVEN-DEVELOPMENT-WITH-AI.md`](tutorial/specificationDrivenAI/SPECIFICATION-DRIVEN-DEVELOPMENT-WITH-AI.md) | Students (optional) | Checked, no change needed |

### doc/tutorial/testing

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/testing/01-RULES-AND-ORCHESTRATION.md`](tutorial/testing/01-RULES-AND-ORCHESTRATION.md) | Students | Updated |
| [`doc/tutorial/testing/02-ADAPTER-CONTRACTS.md`](tutorial/testing/02-ADAPTER-CONTRACTS.md) | Students | Updated |
| [`doc/tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md`](tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md) | Students | Updated |

### doc/tutorial/watchlists

| File | Audience | Disposition |
|---|---|---|
| [`doc/tutorial/watchlists/01-WATCHLIST-COMMANDS.md`](tutorial/watchlists/01-WATCHLIST-COMMANDS.md) | Students (optional) | Updated |
| [`doc/tutorial/watchlists/02-DETECTION-AND-PORTS.md`](tutorial/watchlists/02-DETECTION-AND-PORTS.md) | Students (optional) | Updated |
| [`doc/tutorial/watchlists/03-PERSISTENCE-AND-TESTS.md`](tutorial/watchlists/03-PERSISTENCE-AND-TESTS.md) | Students (optional) | Updated |
| [`doc/tutorial/watchlists/04-PROGRESSIVE-EXTENSIONS.md`](tutorial/watchlists/04-PROGRESSIVE-EXTENSIONS.md) | Students (optional) | Checked, no change needed |
| [`doc/tutorial/watchlists/MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md`](tutorial/watchlists/MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md) | Students (optional) | Checked, no change needed |
| [`doc/tutorial/watchlists/WATCHLISTS-MARKET-SENTINEL.md`](tutorial/watchlists/WATCHLISTS-MARKET-SENTINEL.md) | Students (optional) | Updated |

### scripts/handouts

| File | Audience | Disposition |
|---|---|---|
| [`scripts/handouts/README.md`](https://github.com/alfredorueda/HexaStock/blob/main/scripts/handouts/README.md) | Tooling | New |
