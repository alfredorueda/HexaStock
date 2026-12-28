---
description: Three labs, in this order, in the first part of the term.
---

# The three labs

The course runs three labs in the first part of the term, in this order. They practice the first part of the course: Domain-Driven Design and hexagonal architecture.

| Lab | What you build | Effort | Read first |
|---|---|---|---|
| [Lab 1 · A new price provider](lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) | A new outbound adapter for another stock price provider, behind the existing port | About 3 h plus 90 min of reading | [Sell stages 4 to 9](../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md): ports and adapters |
| [Lab 2 · Lot selection policies](lab-2-lot-selection/LAB-2-LOT-SELECTION.md) | FIFO, LIFO and HIFO as a portfolio policy, decided in the domain | About 8 to 10 h | [Sell stages 1 to 3](../tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md): the domain. Section 3 also uses stages 4 to 9 |
| [Lab 3 · Watchlists and Market Sentinel](lab-3-watchlists/LAB-3-WATCHLISTS.md) | A new watchlist feature with its own hexagon, and a sentinel that sends price alerts | Teams of 4, two to three weeks (core: 16 to 17 h per student) | The [sell-stock tutorial](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) and the [architecture map](../architecture/ARCHITECTURE-MAP.md) |

Lab 3 is the main lab of this first part. The second part of the course is about microservices. Each lab page says what to build and what to hand in.

## Before you start

Use a fresh clone of the assigned revision for each lab unless your instructor has agreed otherwise. Your Lab 3 team can start without merging four different Lab 2 solutions. Copy the commit hash from **Git → Log** for your hand-in.

## Public checks

**Before the first class, run 00 once at home.** You need JDK 25 and Docker running. Testcontainers starts the databases. You do not need an API key, Docker Compose or a running copy of HexaStock. The first run downloads dependencies and the MySQL image.

1. In IntelliJ IDEA, open the **HexaStock root folder** containing `pom.xml` and `.run`. Set **Project SDK** to JDK 25 and let Maven finish importing.
2. Open the selector beside the green ▶ in the top toolbar. Expand **All Configurations** if needed. Select **00 - Check my environment** and click ▶ **Run**.
3. In **Run**, scroll to **Results**. Look for **10 tests, 0 failures, 0 errors, 0 skipped** and **BUILD SUCCESS**. If 00 fails, check the JDK, Docker and the first error before editing code.

![IntelliJ IDEA run selector with the seven numbered Maven configurations](../../.gitbook/assets/intellij-lab-runs.jpg)

**During class, choose your lab.** The checks give feedback on the work still to do. A compilation error or a database that fails to start is never an expected failure.

| Select and run | What to expect before writing code |
| --- | --- |
| **01 - Lab 1 - Price provider** | [Lab1Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab1Checks.java) passes all 8 against the existing Finnhub adapter. This does not test your new provider. |
| **02 - Lab 2 - Lot selection** | [Lab2Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab2Checks.java) passes 2 FIFO checks. The other 9 fail until policy selection, validation and responses work. |
| **03 - Lab 3 - Watchlists** | [Lab3Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab3Checks.java) passes the sign-in check. The other 9 fail with 404 until you add the routes. |

**Work on one failure.** Open a test class and use the green arrow beside a method to **Run** or **Debug** just that method. For example, in `Lab2Checks.saleAndNextSale`, compare the expected cost with the actual cost. Find the first place the chosen policy should have changed the result.

**04 - Fast tests** and **05 - Architecture rules** work without Docker. Run both before editing. **06 - Full verification** runs Maven’s standard build with Docker. Try it on your clean copy. **Before handing in, run your lab and 06 separately.** Maven’s standard build skips the classes ending in `Checks`.

<details>

<summary>Prefer the terminal? Equivalent Maven commands for all seven runs</summary>

Run from the root with the Maven wrapper. In Windows PowerShell replace `./mvnw` with `.\mvnw.cmd` and keep the quotes around the options. Use `git rev-parse HEAD` to record the revision and `./mvnw -version` to check Java.

| Run | Command |
| --- | --- |
| 00 | `./mvnw test "-Dtest=Lab1Checks,Lab2Checks#existingClientsUseFifo,Lab3Checks#anonymousRequestsNeedSignIn"` |
| 01 | `./mvnw test "-Dtest=Lab1Checks"` |
| 02 | `./mvnw test "-Dtest=Lab2Checks"` |
| 03 | `./mvnw test "-Dtest=Lab3Checks"` |
| 04 | `./mvnw test "-Dgroups=fast"` |
| 05 | `./mvnw test "-Dgroups=architecture"` |
| 06 | `./mvnw clean verify` |

For one method use `./mvnw test "-Dtest=Lab2Checks#saleAndNextSale"`. To run your own class use `"-Dtest=MyProviderTest"` or `"-Dtest=SentinelTest"`. For both repository contracts use `"-Dtest=JpaPortfolioRepositoryContractTest,MongoPortfolioRepositoryContractTest"`.

</details>

### What else should I test?

* **Lab 1.** Keep the original as a control. For option B, copy it as `MyProviderTest`, change the profile, properties, request matcher and response bodies, then run the copy with its green arrow. Confirm a deliberately wrong symbol makes the test fail. For option A, use the same examples in your adapter tests and record the sale separately.
* **Lab 2.** Check the second sale after reload, the rejected sale and the history. Run `JpaPortfolioRepositoryContractTest` and `MongoPortfolioRepositoryContractTest` with Docker. Add your own checks of lot identities, ties and old records as described in section 3. The supplied HTTP suite uses MySQL. The required storage demonstration can still use either database.
* **Lab 3.** Check the eight routes, rounding, duplicates, repeated activation and simultaneous edits. Align names with your documented API if necessary. Two HTTP requests may run sequentially, so also coordinate two database transactions. For the sentinel, implement [Lab3CycleContract.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/Lab3CycleContract.java) in a test class called `SentinelTest`, connect `runCycles` to your service and recording fakes, then run `SentinelTest` with its green arrow. Its ten cases check your service. Your own fakes decide which alerts fire, so test equality and the active filter again on [MySQL](lab-3-watchlists/03-PERSISTENCE-AND-TESTS.md#adapter-contract-tests). Check the full signal and both channels separately.

For a live demonstration, follow [the application setup](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) with the profiles in your lab. Use a disposable database. The example recreates the MySQL schema. Include your revision, profiles and steps to repeat the demo. Use fictitious data and keep credentials out of the repository, logs and screenshots.

**Green does not mean finished.** These checks cannot see everything: a wrong solution can pass them all. Your teacher also reads your code, your own tests and your explanations, and can check the same rules with other data. If you adapt a check, explain why and do not make it weaker. Add a case of your own that would catch a plausible mistake.

{% hint style="info" %}

Want more practice? The [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) are optional: short comprehension questions after the sell stages, and a few coding exercises.

{% endhint %}
