# CI Configuration and Report Locations

**Goal:** understand which checks the repository runs and where their evidence is produced.

![The job build-and-test runs five test steps in order: architecture rules, fast tests, full build, lab checks and one sale in Chrome. The job frontend checks the React application. The ruleset and SonarCloud sit outside them](.gitbook/assets/ci-pipeline.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/diagrams/Rendered/ci-pipeline.svg)

## The checked-in workflow

[build.yml](https://github.com/alfredorueda/HexaStock/blob/main/.github/workflows/build.yml) defines two jobs, `build-and-test` and `frontend`. They run at the same time, for pushes to `main` and pull requests targeting `main`.

`build-and-test` checks the Java application. It checks out the repository, installs Temurin JDK 25 and prints Docker diagnostics. Then it runs five steps:

| Step | Command | Needs Docker? |
|---|---|---|
| Architecture rules | `./mvnw -B -U -ntp test -Dgroups=architecture` | No |
| Fast tests | `./mvnw -B -ntp test -Dgroups=fast` | No |
| Full build and tests | `./mvnw -B -ntp clean verify` | Yes |
| Student lab starting checks | The command of the [public checks](doc/labs/LABS.md#public-checks) | Yes |
| Buy and sell in Chrome | `npm run e2e --prefix frontend -- --project=desktop-light` | Yes |

If a step fails, the later test steps do not run.

* **Full build.** Testcontainers supplies MySQL and MongoDB.
* **Lab checks.** Ten cases that pass before you start a lab. Most of the others fail until you write the solution, so CI does not run them.
* **Chrome.** CI starts the packaged application with MySQL and simulated prices. In Chrome, a new user signs up, buys, sells and reads the receipt.

This job has a 20-minute timeout. A successful build is a test result, not a deployment: this file defines CI, not an application release pipeline.

`frontend` checks the [React front end](doc/frontend/FRONTEND.md) with Node 24, in the `frontend/` folder: `npm ci`, `npm run lint`, `npm test` and `npm run build`. It needs neither Java nor Docker. The complete set of browser tests (three screen sizes, two themes, several sessions) runs only on your computer: [how to run it](https://github.com/alfredorueda/HexaStock/blob/main/frontend/README.md).

## The check on Windows

[windows.yml](https://github.com/alfredorueda/HexaStock/blob/main/.github/workflows/windows.yml) runs on Windows the commands that students type there:

* in PowerShell, the Maven wrapper, the fast tests and the options between quotes;
* in Git Bash, the [comparison of the two sales](doc/learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md);
* the front end, with its tests and its development server.

The project folder has a space and an accent in its name, like many home folders, and Java uses Catalan number formats. The tests that need Docker are not here: GitHub's Windows machines cannot run the Linux containers of MySQL and MongoDB.

To start it, open **Actions**, choose **Windows check** and press **Run workflow**. It also runs when a pull request changes the wrapper, the line-ending rules, the comparison script or the check itself.

## Find the reports

HexaStock is one Maven module, so every report is under the root `target/` folder.

| Evidence | Generated location | Uploaded artifact |
|---|---|---|
| Surefire test results | `target/surefire-reports/` | `test-results` |
| JaCoCo coverage | `target/site/jacoco/` | `jacoco-reports` |

There is no Failsafe step. When `build-and-test` fails, a diagnostic step prints the Surefire `.txt` reports that mention a failure or an exception. If the Chrome step fails, read its output in the job log: no artifact holds its evidence.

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

1. Run the first three commands above locally with JDK 25 and Docker.
2. Open a focused pull request and inspect the check for its latest commit.
3. Read failed-test output or the reports in `target/` when the build fails.
4. Confirm artifact contents rather than relying on the upload step's status.
5. Confirm which checks the repository requires before merging.

Continue with the [CI explanation](CI_DISCIPLINE_WALKTHROUGH.md) or the [classroom demonstration](CI_DEMO_SCRIPT.md).
