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

Use a fresh clone of the assigned revision for each lab unless your instructor has agreed otherwise. Your Lab 3 team can start without merging four different Lab 2 solutions. Record the commit hash for your hand-in with `git rev-parse HEAD` or copy it from your IDE’s Git log.

## Public checks

Run every check from a terminal with the included Maven wrapper or from any Java IDE with Maven support. In an IDE, import the root `pom.xml` and use the goals and options after `./mvnw`. For example, `./mvnw test "-Dgroups=fast"` becomes `test -Dgroups=fast` in the Maven runner.

### First run at home

**Run only 00 - Check my environment.** Use JDK 25 and start Docker. Testcontainers starts the databases. You need no API key, Docker Compose or running copy of HexaStock. The first run downloads dependencies and the MySQL image.

From the repository root, run the following command. In Windows PowerShell, replace `./mvnw` with `.\mvnw.cmd` and keep the quotes around the options.

```bash
./mvnw test "-Dtest=Lab1Checks,Lab2Checks#existingClientsUseFifo,Lab3Checks#anonymousRequestsNeedSignIn"
```

Look for **10 tests, 0 failures, 0 errors, 0 skipped** and **BUILD SUCCESS**. If all ten pass, **stop here until class**. If 00 fails, check `./mvnw -version`, Docker and the first error before editing code.

<details>

<summary>Optional IntelliJ IDEA shortcuts for ISD classes</summary>

ISD students have access to IntelliJ IDEA. The seven numbered configurations in `.run` save typing and make it easy to repeat the same Maven commands during class.

1. Open the **HexaStock root folder** containing `pom.xml` and `.run`. Set **Project SDK** to JDK 25 and let Maven finish importing.
2. Open the selector beside the green ▶ in the top toolbar. Expand **All Configurations** if needed. Select **00 - Check my environment** and click ▶ **Run**.
3. Scroll to **Results** and check the same totals as above.

![IntelliJ IDEA run selector with the seven numbered Maven configurations](../../.gitbook/assets/intellij-lab-runs.jpg)

</details>

### During class, run just your assigned lab

| Check | Command from the repository root | Docker |
| --- | --- | --- |
| 01 · Lab 1 | `./mvnw test "-Dtest=Lab1Checks"` | Yes |
| 02 · Lab 2 | `./mvnw test "-Dtest=Lab2Checks"` | Yes |
| 03 · Lab 3 | `./mvnw test "-Dtest=Lab3Checks"` | Yes |
| 04 · Fast tests | `./mvnw test "-Dgroups=fast"` | No |
| 05 · Architecture rules | `./mvnw test "-Dgroups=architecture"` | No |
| 06 · Full verification | `./mvnw clean verify` | Yes |

**Why does Maven report BUILD FAILURE after 00 passed?** Runs 02 and 03 test features missing from the starter. Maven reports the whole run in red even if just one example fails. Compare the **Results** line with the table before changing your setup. These counts apply to a fresh clone with **0 errors and 0 skipped**. If compilation fails, Docker cannot start or a previously green test breaks, investigate that first.

| Lab check | On a fresh clone | Goal for this suite |
| --- | --- | --- |
| [**01 - Lab 1 - Price provider**](lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) | [Lab1Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab1Checks.java) passes all 8 against Finnhub. | Keep 8/8 and test your new provider separately. |
| [**02 - Lab 2 - Lot selection**](lab-2-lot-selection/LAB-2-LOT-SELECTION.md) | [Lab2Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab2Checks.java) passes 2 FIFO checks and reports 9 failures. | 11/11 green |
| [**03 - Lab 3 - Watchlists**](lab-3-watchlists/LAB-3-WATCHLISTS.md) | [Lab3Checks](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab3Checks.java) passes the sign-in check. The other 9 fail with HTTP 404. | 10/10 green for the example API |

**Work on one failure.** Try `./mvnw test "-Dtest=Lab2Checks#saleAndNextSale"` or debug that method in your IDE. Compare the expected cost with the actual cost. Find the first place the chosen policy should have changed the result.

**04 - Fast tests** and **05 - Architecture rules** work without Docker. Run both before editing. **06 - Full verification** runs Maven’s standard build with Docker. Try it on your clean copy. **Before handing in, run your lab and 06 separately.** Maven’s standard build skips the classes ending in `Checks`.

### What else should I test?

* **Lab 1.** Keep the original as a control. For option B, copy it as `MyProviderTest`, change the profile, properties, request matcher and response bodies, then run `./mvnw test "-Dtest=MyProviderTest"`. Confirm a deliberately wrong symbol makes the test fail. For option A, use the same examples in your adapter tests and record the sale separately.
* **Lab 2.** Check the second sale after reload, the rejected sale and the history. With Docker running, check both adapters with `./mvnw test "-Dtest=JpaPortfolioRepositoryContractTest,MongoPortfolioRepositoryContractTest"`. Add your own checks of lot identities, ties and old records as described in section 3. The supplied HTTP suite uses MySQL. The required storage demonstration can still use either database.
* **Lab 3.** Check the eight routes, rounding, duplicates, repeated activation and simultaneous edits. Align names with your documented API if necessary. Two HTTP requests may run sequentially, so also coordinate two database transactions. For the sentinel, implement [Lab3CycleContract.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/Lab3CycleContract.java) in a test class called `SentinelTest`, connect `runCycles` to your service and recording fakes, then run `./mvnw test "-Dtest=SentinelTest"`. Its ten cases check your service. Your own fakes decide which alerts fire, so test equality and the active filter again on [MySQL](lab-3-watchlists/03-PERSISTENCE-AND-TESTS.md#adapter-contract-tests). Check the full signal and both channels separately.

For a live demonstration, follow [the application setup](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) with the profiles in your lab. Use a disposable database. The example recreates the MySQL schema. Include your revision, profiles and steps to repeat the demo. Use fictitious data and keep credentials out of the repository, logs and screenshots.

**Green does not mean finished.** These checks cannot see everything: a wrong solution can pass them all. Your teacher also reads your code, your own tests and your explanations, and can check the same rules with other data. If you adapt a check, explain why and do not make it weaker. Add a case of your own that would catch a plausible mistake.

{% hint style="info" %}

Want more practice? The [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) are optional: short comprehension questions after the sell stages, and a few coding exercises.

{% endhint %}
