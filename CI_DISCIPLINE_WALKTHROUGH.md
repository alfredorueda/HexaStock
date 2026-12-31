# How Continuous Integration Protects Main

**Goal:** distinguish tests, a CI workflow and merge protection.

**Prerequisites:** basic Git commits and pull requests. **Reading time:** about 8 minutes.

## Three mechanisms work together

A test encodes an expectation. The CI workflow runs those expectations for a proposed change. A repository ruleset decides which results must be present before the change can merge.

```mermaid
flowchart TD
    A[Focused change] --> B[Run relevant local tests]
    B --> C[Push and open a pull request]
    C --> D[CI runs its five test steps]
    D --> E{Required checks pass?}
    E -->|No| F[Inspect failure and correct change]
    F --> B
    E -->|Yes| G[Check remaining merge requirements]
    G --> H[Merge into main]
    style B fill:#e8f5f2,stroke:#157f78
    style D fill:#e8f5f2,stroke:#157f78
    style F fill:#fff1dc,stroke:#b87918
```

A green check is necessary when required by the ruleset, but other conditions can still prevent merging: conflicts, branch freshness or required approvals, for example.

## Why the fast tests run first

HexaStock is one Maven module. The job `build-and-test` runs five test steps (a second job, `frontend`, checks the React application at the same time):

1. **Architecture rules:** the ArchUnit tests, in seconds.
2. **Fast tests:** domain, services, mappers and provider adapters. No database, no Docker.
3. **Full build and tests:** the standard Maven suite, including the Testcontainers database tests.
4. **Starting checks of the labs:** the [public checks](doc/labs/LABS.md#public-checks) that must pass before a student writes any code.
5. **One sale in Chrome:** a new user signs up, buys and sells in the packaged application, with MySQL.

If a test step fails, the remaining test steps are skipped. Diagnostics and report uploads can still run. A domain calculation error covered by a fast test fails in step 2, before a database container starts. Step 3 exercises the databases. Step 5 can reveal a mismatch between the browser and the API.

Timings depend on dependencies, image downloads, runners and workload. In December 2026 this job took between three and a half and five minutes, and its first two steps less than one minute. Treat that as an observation, not a guaranteed duration.

The workflow triggers on pushes to `main` and pull requests targeting `main`. It does not run for every arbitrary branch push before a pull request exists.

## What the ruleset adds

The main-branch rules require changes to arrive through pull requests and require `build-and-test`. They also prevent deletion and non-fast-forward updates. These are repository settings, not behaviors encoded by Maven.

A pull request can be textually mergeable while blocked by required checks. Conversely, a passing build does not resolve a textual conflict. Inspect both kinds of status.

See [CI configuration](CI_SETUP.md) for the current workflow, report locations and the command for inspecting active rules.

## Historical evidence

[PR #30](https://github.com/alfredorueda/HexaStock/pull/30) recorded a deliberate regression: omitting the cash deduction in `Portfolio.buy`. Its reported run had three failing domain tests and was blocked; the PR was closed without merging.

[PR #31](https://github.com/alfredorueda/HexaStock/pull/31) delivered the original CI walkthrough through a passing pull request. These are records of those revisions and settings, not a substitute for inspecting today's active configuration.

To observe the mechanism yourself, use the [demonstration script](CI_DEMO_SCRIPT.md) in a personal fork.

## Passing tests still need review

A test suite can pass after an assertion is weakened or a case is removed. Reviewers should compare changed requirements, implementation and assertions. Coverage shows executed lines; it does not show whether the assertions are meaningful.

Possible additional controls include required reviews, CODEOWNERS for sensitive paths and mutation testing. These are distinct configuration or tooling choices, not all existing guarantees of this repository. A CODEOWNERS file alone does not require approval unless the corresponding protection rule is enabled.

SonarCloud checks may appear through a connected service. The checked-in CI workflow does not itself run a scanner or enforce a Sonar quality gate. See [the configuration reference](CI_SETUP.md) before making coverage or merge-gate claims.

## Recover from a rejected direct push

A rejected push leaves local commits intact. If you accidentally committed on local `main`, preserve the work on a contribution branch:

```bash
git switch -c docs/my-change
git push -u origin docs/my-change
```

Then open a pull request against `main`. There is no need to discard the work with `git reset --hard`. Check for uncommitted changes before any later branch cleanup.

## Checkpoint

Why does “the code compiles” not mean “the change can merge”?

**Answer:** compilation is only one build step. Tests, required status checks and repository rules add independent conditions. None of them removes the need to review whether the behavior is correct.

For a smaller example, see [ci-demo-java](https://github.com/alfredorueda/ci-demo-java). It introduces the same mechanism with a smaller test suite.
