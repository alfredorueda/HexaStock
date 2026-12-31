# Start Here: Your First Steps in HexaStock

**Goal** · Work out how a sale changes Alice’s cash and shares, then find the Java test that checks your prediction.

Alice keeps her cash and shares together in a **portfolio**. We will work in dollars and leave out fees and taxes. For the Java example, you only need to know how to read a class and call a method.

## Begin with a concrete problem

**One share.** Alice buys a share in Apple for 100.00 and sells it for 150.00. She receives **150.00** in cash. Her profit is **50.00** because she paid 100.00 for the share.

**A partial sale.** Suppose Alice buys 10 shares at 100.00 each and sells 4 at 150.00 each. How many shares does she keep? How much does she receive and how much does she earn?

<details>

<summary>Check the partial sale</summary>

Alice keeps **6 shares**. She receives **600.00** (4 × 150.00). The four shares cost her 400.00, so her profit is **200.00**.

</details>

**Two purchase prices.** Start again. Alice buys 10 Apple shares at 100.00 each, then 5 more at 120.00. Each purchase forms a **lot**. If she sells 4 shares at 150.00, she still receives 600.00. But did those four shares cost her 100.00 each or 120.00 each?

HexaStock takes shares from the oldest lot first. This rule is called **first in, first out (FIFO)**. All four shares would come from the first lot, so the profit would still be 200.00.

**Across two lots.** What if Alice sells **12 of the original 15 shares** at 150.00 each? Apple’s stock symbol is `AAPL`. Predict how many shares come from each lot before you look at the picture.

![FIFO sells 10 shares from Lot 1, then 2 from Lot 2](../../.gitbook/assets/alice-sale-at-a-glance.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/alice-sale-at-a-glance.svg)

1. Alice receives **1800.00** (12 × 150.00).
2. FIFO takes all 10 shares from the first lot and 2 from the second. **3 shares** remain in the second lot.
3. The shares she sold cost **1240.00** (10 × 100.00 + 2 × 120.00). Her profit is **560.00** (1800.00 − 1240.00).

## Run the smallest useful check

{% stepper %}
{% step %}

### Install JDK 25 and Git

The project includes a Maven wrapper. You can run the tests from a terminal or import `pom.xml` in any Java IDE with Maven support. The [numbered IntelliJ IDEA shortcuts](../labs/LABS.md#public-checks) are optional for ISD classes.

{% endstep %}
{% step %}

### Clone the project and run PortfolioTest

```bash
git clone https://github.com/alfredorueda/HexaStock.git
cd HexaStock
./mvnw test -Dtest=PortfolioTest
```

Start with one class of fast tests, `PortfolioTest`. You can run it without starting Spring Boot, Docker or a database. The first run needs network access to download dependencies. On Windows, use `.\mvnw.cmd` instead of `./mvnw`. In PowerShell, put an option that contains a dot or a comma between double quotes, as in `"-Dtest=PortfolioTest,HoldingTest"`.

{% endstep %}
{% endstepper %}

{% hint style="success" %}

**Expected result:** Maven reports `BUILD SUCCESS`. If it fails, run `./mvnw -version`: it must show `Java version: 25`. If it shows another version, set `JAVA_HOME` to the folder of JDK 25. Then read the first error.

{% endhint %}

## Find Alice’s sale in the test

Open [PortfolioTest.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java) and search for `balanceBeforeSell`. Find the call to `fundedPortfolio.sell` and the checks below it. Each `assertEquals` compares an expected value with the value the program produced.

Which check would fail if the program added only the profit to Alice’s cash?

<details>

<summary>Find the cash check</summary>

```java
assertEquals(balanceBeforeSell.add(Money.of("1800.00")), fundedPortfolio.getBalance());
```

Alice paid for the shares when she bought them, so the full 1800.00 comes in when she sells.

</details>

## Checkpoint

Start again with the same 15 shares. Alice tries to sell **16**. What should happen to her cash and the two lots?

<details>

<summary>Check your answer</summary>

The sale must fail. Her cash must stay the same and the lots must still contain 10 and 5 shares. Find `shouldThrowExceptionWhenSellingMoreSharesThanOwned` in the same file. Notice what the test checks after the exception.

</details>

**You can stop here.** For the next step in class, [find the layers you used in IAL](../architecture/LAI-TO-DSI.md). If you are studying independently, [try another sale on paper in Stage 1](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md). The rest of this page is a guide to the book.

## Follow one path, not the entire library

| Inside the sell tutorial | Read or do | You are ready when you can… |
| --- | --- | --- |
| Understand the behavior | [Stage 1](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) | calculate the example on paper |
| Test a Java object | [Stage 2](../tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) | identify setup, action and assertions |
| Follow the rule | [Stage 3](../tutorial/sellStocks/SELL-STOCK-03-FIFO.md) | trace which lots are consumed |
| Connect the application | [Stages 4–6](../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | distinguish HTTP, orchestration and storage |
| Handle failure and competition | [Stages 7–9](../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) | explain rollback, concurrency and test scope |

The [complete learning path](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) gives study times. Each of the [three labs](../labs/LABS.md) comes right after the stages it needs; the [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) are optional practice.

## Learn the vocabulary when you need it

| Word | Meaning | In this project |
| --- | --- | --- |
| Domain | The subject the program models | Cash, holdings, purchases and sales |
| Business rule | A condition the operation must respect | Do not sell more shares than are owned |
| Invariant | A rule that must hold after each permitted change | A lot's remaining quantity cannot be negative |
| Use case | One task the application performs | Sell shares from a portfolio |
| Port | An interface describing a capability | Fetch a stock price or save a portfolio |
| Adapter | Code connecting a port to a technology | Read a quote from an HTTP API |
| Test | An executable check of a stated expectation | Selling 12 shares leaves 3 |

## Find your way in the code

The code is organized **by feature first**. Open `src/main/java/io/github/alfredorueda/hexastock`:

```text
portfolio/    portfolios, cash, buy and sell, history, reports
marketdata/   stock quotes and closing prices
identity/     users: register, sign in, sessions
shared/       Money, Price, ShareQuantity, Ticker, UserId
bootstrap/    wiring and security
```

Each feature has `domain` (rules), `application` (use cases) and `adapter` (web, database, providers) parts; the sale lives in `portfolio`. Every portfolio belongs to one user, who must sign in to use it. The [architecture map](../architecture/ARCHITECTURE-MAP.md) shows the whole picture.

To include the use cases and architecture rules, run all the fast tests with `./mvnw test -Dgroups=fast`.

For HTTP and databases, see the repository [setup instructions](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application). Before you send requests, [sign in](../frontend/02-SIGNING-IN.md); [calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http) does it for you.

To see the use cases in a browser, start the [front end](../frontend/FRONTEND.md).

## Understand the scope of each reading

* **Current code:** behavior in `src/main/java`, with linked tests.
* **Lab:** one of the three course labs. You design and build a new requirement, so its classes are not in `main`.
* **Extra exercise:** optional practice, either questions about the current code or a small new requirement to build.
* **Proposal:** a possible change to the design; its classes may not exist in the code.
* **Advanced review:** an assessment of alternatives; its recommendations are not automatically in the code.

Next, [connect your IAL ticketing project to HexaStock](../architecture/LAI-TO-DSI.md).
