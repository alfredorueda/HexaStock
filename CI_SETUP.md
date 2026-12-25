# CI Configuration and Report Locations

**Goal:** understand which checks the repository runs and where their evidence is produced.

![The job build-and-test runs three test steps, and the job frontend checks the React application; the ruleset and SonarCloud sit outside them](.gitbook/assets/ci-pipeline.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/diagrams/Rendered/ci-pipeline.svg)

## The checked-in workflow

[build.yml](https://github.com/alfredorueda/HexaStock/blob/main/.github/workflows/build.yml) defines two jobs, `build-and-test` and `frontend`. They run at the same time, for pushes to `main` and pull requests targeting `main`.

`build-and-test` checks the Java application. It checks out the repository, installs Temurin JDK 25 and prints Docker diagnostics. Then it runs three steps, cheapest first:

| Step | Command | Needs Docker? |
|---|---|---|
| Architecture rules | `./mvnw -B -U -ntp test -Dgroups=architecture` | No |
| Fast tests | `./mvnw -B -ntp test -Dgroups=fast` | No |
| Full build and tests | `./mvnw -B -ntp clean verify` | Yes |

If a step fails, the later test steps do not run. Testcontainers supplies MySQL and MongoDB for the last step. This job has a 20-minute timeout. A successful build is a test result, not a deployment: this file defines CI, not an application release pipeline.

`frontend` checks the [React front end](doc/frontend/FRONTEND.md) with Node 24, in the `frontend/` folder: `npm ci`, `npm run lint`, `npm test` and `npm run build`. It needs neither Java nor Docker. The tests that drive a real browser (`npm run e2e`) need the running application, so you run them on your computer.

## Find the reports

HexaStock is one Maven module, so every report is under the root `target/` folder.

| Evidence | Generated location | Uploaded artifact |
|---|---|---|
| Surefire test results | `target/surefire-reports/` | `test-results` |
| JaCoCo coverage | `target/site/jacoco/` | `jacoco-reports` |

There is no Failsafe step. When `build-and-test` fails, a diagnostic step prints the Surefire `.txt` reports that mention a failure or an exception.

The upload steps run even after a failure. A green upload step does not prove the report you need is inside, so open the artifact and check.

## Distinguish Sonar analysis from this workflow

SonarCloud analyzes `main` and pull requests with its **automatic analysis**, a service connected to the repository. The checked-in `build.yml` contains no Sonar scanner and no quality-gate step. SonarCloud adds its own checks to a pull request, and the ruleset does not require them.

Automatic analysis reads [`.sonarcloud.properties`](.sonarcloud.properties), follows the Maven layout (`src/main/java`, `src/test/java`) and **does not import coverage**. Coverage is in the JaCoCo report that this workflow uploads. Do not infer from the badge that SonarCloud has seen that report.

To get coverage into SonarCloud, switch to CI-based analysis: turn off automatic analysis in the SonarCloud project, add a scanner step to the workflow with a `SONAR_TOKEN` secret, point it at `target/site/jacoco/jacoco.xml`, and check the analysis logs. Keep tokens out of source control.

## Inspect branch protection

The repository uses a ruleset for `main`, requiring a pull request and the `build-and-test` status check. The `frontend` check is visible in the pull request, but the ruleset does not require it. Protection is hosted GitHub configuration, separate from the workflow YAML. Inspect the active rules when reproducing the setup in another repository:

```bash
gh api repos/alfredorueda/HexaStock/rules/branches/main
```

Forking the source does not reproduce the upstream repository's protection settings. A visible check is only a merge gate if the active rules require it.

## Verify a setup change

1. Run the three Maven commands above locally with JDK 25 and Docker.
2. Open a focused pull request and inspect the check for its latest commit.
3. Read failed-test output or the reports in `target/` when the build fails.
4. Confirm artifact contents rather than relying on the upload step's status.
5. Confirm which checks the repository requires before merging.

Continue with the [CI explanation](CI_DISCIPLINE_WALKTHROUGH.md) or the [classroom demonstration](CI_DEMO_SCRIPT.md).
