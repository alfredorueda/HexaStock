# 3. Verify the Assembled System

**Goal:** connect test results to claims that are neither too weak nor too broad.

## Integration: cross the configured boundaries

The REST integration tests start Spring Boot, sign in a user, send HTTP requests with RestAssured and use a database created by Testcontainers. The trading scenarios check sale amounts and remaining holdings after purchases and sales.

![The trading integration test: real HTTP, Spring and MySQL, with a fixed-price test adapter](../../../.gitbook/assets/read-testing-integration-run.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/testing/diagrams/Rendered/testing-integration-run.svg)

The price provider is controlled rather than live. A full application test therefore exercises the selected assembly; it is not a test of every production service or every profile combination. Separate MongoDB concurrency integration tests exercise that adapter's transactional behavior.

When a domain test passes and an integration test fails, investigate mapping, setup, transactions and wiring. Do not assume wiring is the only possible cause: the tests may use different inputs or expectations.

## Architecture: read the rules

The rules are written once in `ArchitectureRules`. Four test classes in the `architecture` test package run them. The first three check the compiled production classes:

| Test class | What it checks |
|---|---|
| `HexagonalArchitectureTest` | Rules 1–7 and 6b: the layers inside every feature. Example: the domain is plain Java. Rule 13: only the persistence adapters rebuild a stored portfolio. Rule 14: every portfolio use case takes the signed-in user first. |
| `FeatureBoundariesTest` | Rules 8–11b: the borders between features. Example: `portfolio` uses `marketdata` only through its public contract (use cases such as `GetStockPriceUseCase` and domain types such as `StockPrice`). |
| `ArchitectureCoverageTest` | Rule 12: every production class lives in a known layer, so no class escapes the other rules. |
| `ArchitectureRulesCatchViolationsTest` | Small, deliberately broken classes prove that most of the rules really fail. |

The full list of rules is in the [architecture map](../../architecture/ARCHITECTURE-MAP.md).

HexaStock is one Maven module, so a forbidden import still compiles. These tests make the build fail when they run. They are specific static dependency rules: they do not forbid every dependency, see reflection, class names in strings or compile-time constants, or prove runtime behavior.

Run the architecture checks without a database or Docker:

```bash
./mvnw test -Dgroups=architecture
```

To watch a rule fail on purpose, follow [Lesson: let the build guard the boundaries](../../learning/LESSON-GUARD-THE-BOUNDARIES.md).

## Traceability: inspect the assertions

`@SpecificationRef` associates a test with a requirement identifier. It is metadata, not a runner or coverage guarantee. The Gherkin files are not executed by Cucumber.

There is one feature file per user story.

A concrete example shows why references need review. The transaction-history integration test sends `type=PURCHASE` and expects both the deposit and the purchase, because `TransactionService` ignores that parameter. An earlier version only checked that at least one record came back. It carried the same `@SpecificationRef` and passed too, but it would have passed with a working filter as well. The annotation did not show the difference; the assertion does.

When reviewing a scenario, compare its preconditions and every observable outcome with the test. Check values and state, not only that a response exists.

## Report the limits of evidence

A successful suite means its executed assertions passed in that environment. It does not establish complete requirement coverage, deployment readiness or absence of defects. Coverage measures execution, not assertion quality; a high percentage alone cannot establish correctness.

For a useful test report, record the revision, command, environment, failures and skipped tests. Cite counts from the actual test reports instead of copying a stale total into a chapter.

## Checkpoint

Suppose that a test carries `@SpecificationRef(value = "US-08.AC-2", level = TestLevel.INTEGRATION)` but only checks that a list is nonempty. What should a reviewer do?

<details>

<summary>Check your answer</summary>

Compare the requirement with the assertions. If the requirement is filtering, add checks for inclusion and exclusion of transaction types when implementing that behavior. The annotation alone is insufficient evidence.

</details>

[Previous: adapters](02-ADAPTER-CONTRACTS.md) · [Back to the test map](../TESTING-STRATEGY.md) · [Traceability guide](../README.md)
