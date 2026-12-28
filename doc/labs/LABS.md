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

Use a clean copy of the assigned `main` revision for each lab unless your instructor has arranged a shared starting point. Record the revision with `git rev-parse HEAD`. Your Lab 3 team can start without merging four different Lab 2 solutions.

From the repository root, confirm JDK 25 with `./mvnw -version`. Run `./mvnw test -Dgroups=fast` and `./mvnw test -Dgroups=architecture` before editing. With Docker running, check `./mvnw clean verify`. Testcontainers starts the test databases. For an interactive run, follow [the application setup](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) with the profiles in your lab. Use a disposable database. The example recreates the MySQL schema. On Windows use `.\mvnw.cmd` and quote each `-D` option in PowerShell.

Include the revision, profiles and commands needed to repeat your demonstration. Use fictitious data and keep credentials out of the repository, console extracts and screenshots.

## Public checks

Use these tests as feedback while you work. **They help you; they are not your grade.** Run this first, with Docker running. You need no API key and no running application.

```sh
./mvnw test '-Dtest=Lab1Checks,Lab2Checks#existingClientsUseFifo,Lab3Checks#anonymousRequestsNeedSignIn'
```

All **10 starting checks** should pass. If they fail, check Java, Docker and the first error in `target/surefire-reports` before changing your code. The same command runs in continuous integration. Then choose your lab below. Commands without `-Dtest` skip the `Checks` classes, so `./mvnw clean verify` stays green while your lab is incomplete. Before you hand in, run the command of your lab and `./mvnw clean verify`.

| Lab and source | Command | What to expect on the starting revision |
|---|---|---|
| 1 · [Lab1Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab1Checks.java) | `./mvnw test -Dtest=Lab1Checks` | 8 pass against the reference adapter and a local HTTP server. Adapt a copy to your provider. |
| 2 · [Lab2Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab2Checks.java) | `./mvnw test -Dtest=Lab2Checks` | 2 pass for FIFO. 9 fail until you implement policy selection, validation and responses. |
| 3 · [Lab3Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab3Checks.java) | `./mvnw test -Dtest=Lab3Checks` | 1 passes for sign-in. 9 fail with 404 until you add the routes. |

A failure is a starting point. Run one method with `./mvnw test '-Dtest=Lab2Checks#saleAndNextSale'`, compare expected and actual values, then trace the first difference back to the rule. A build or database startup error is never an expected exercise failure.

* **Lab 1.** Keep the original as a control. For option B, copy it as `MyProviderTest`, change the profile, properties, request matcher and response bodies, then run `./mvnw test -Dtest=MyProviderTest`. Confirm a deliberately wrong symbol makes the test fail. For option A, use the same examples in your adapter tests and record the sale separately.
* **Lab 2.** Check the second sale after reload, the rejected sale and the history. Also run `./mvnw test -Dtest=JpaPortfolioRepositoryContractTest,MongoPortfolioRepositoryContractTest`. Add your own checks of lot identities, ties and old records as described in section 3. The supplied HTTP suite uses MySQL. The required storage demonstration can still use either database.
* **Lab 3.** Check the eight routes, rounding, duplicates, repeated activation and simultaneous edits. Align names with your documented API if necessary. Two HTTP requests may run sequentially, so also coordinate two database transactions. For the sentinel, implement [Lab3CycleContract.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/Lab3CycleContract.java) in a test class called `SentinelTest`, connect `runCycles` to your service and recording fakes, then run `./mvnw test -Dtest=SentinelTest`. Its ten cases check your service. Your own fakes decide which alerts fire, so test equality and the active filter again on [MySQL](lab-3-watchlists/03-PERSISTENCE-AND-TESTS.md#adapter-contract-tests). Check the full signal and both channels separately.

**Green does not mean finished.** These checks cannot see everything: a wrong solution can pass them all. Your teacher also reads your code, your own tests and your explanations, and can check the same rules with other data. If you adapt a check, explain why and do not make it weaker. Add a case of your own that would catch a plausible mistake.

{% hint style="info" %}

Want more practice? The [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) are optional: short comprehension questions after the sell stages, and a few coding exercises.

{% endhint %}
