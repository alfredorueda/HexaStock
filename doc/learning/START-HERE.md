# Start Here: Your First Steps in HexaStock

**Goal:** understand what the application does and take a small first step.

You need no experience with Domain-Driven Design (DDD), Hexagonal Architecture or finance. You should be able to read a Java class and call a method.

## Begin with a concrete problem

Alice keeps track of cash and shares she owns. She buys 10 AAPL shares at 100.00 each, then another 5 at 120.00. Later she sells 12 at 150.00.

![FIFO sells 10 shares from Lot 1, then 2 from Lot 2](../../.gitbook/assets/read-alice-sale-at-a-glance.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/alice-sale-at-a-glance.svg)

The application must answer three questions:

1. How much cash does Alice receive? **1800.00**: 12 × 150.00.
2. Which purchases did those shares come from? Using **FIFO** (first in, first out), the oldest purchase supplies 10 and the next supplies 2.
3. What did the sold shares originally cost? **1240.00**: 10 × 100.00 + 2 × 120.00. The profit is **560.00**, and Alice retains 3 shares.

Cash, shares and history must change together. The architecture organizes that work so you can test each rule.

**[One sale, two architectures](TRACE-A-SALE-IN-BOTH-VERSIONS.md)** — Compare layered and hexagonal HexaStock. Both put the trading rules in the domain. Follow Alice’s sale to see who saves the result.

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

You will meet *aggregate*, *value object*, *transaction* and *dependency inversion* later, when you need them.

## Follow one path, not the entire library

| Inside the sell tutorial | Read or do | You are ready when you can… |
| --- | --- | --- |
| Understand the behavior | [Stage 1](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) | calculate the example on paper |
| Test a Java object | [Stage 2](../tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) | identify setup, action and assertions |
| Follow the rule | [Stage 3](../tutorial/sellStocks/SELL-STOCK-03-FIFO.md) | trace which lots are consumed |
| Connect the application | [Stages 4–6](../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | distinguish HTTP, orchestration and storage |
| Handle failure and competition | [Stages 7–9](../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) | explain rollback, concurrency and test scope |

The [complete learning path](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) gives study times. Each of the [three labs](../labs/LABS.md) comes right after the stages it needs; the [extra exercises](../extra-exercises/EXTRA-EXERCISES.md) are optional practice.

## Run the smallest useful check

{% stepper %}
{% step %}

### Install JDK 25 and Git

No Maven install is needed: the project includes a Maven wrapper.

{% endstep %}
{% step %}

### Clone and run the fast tests

```bash
git clone https://github.com/alfredorueda/HexaStock.git
cd HexaStock
./mvnw test -Dgroups=fast
```

This runs the fast tests (business rules, use cases and architecture rules) without starting the Spring Boot application, a database or a real market-price service. The first run needs network access to download dependencies. On Windows, use `.\mvnw.cmd` instead of `./mvnw`. In PowerShell, put an option that contains a dot or a comma between double quotes, as in `"-Dtest=PortfolioTest,HoldingTest"`.

{% endstep %}
{% endstepper %}

{% hint style="success" %}

**Expected result:** Maven reports `BUILD SUCCESS`. If it fails, run `./mvnw -version`: it must show `Java version: 25`. If it shows another version, set `JAVA_HOME` to the folder of JDK 25. Then read the first error.

{% endhint %}

For HTTP and databases, see the repository [setup instructions](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application). Before you send requests, [sign in](../frontend/02-SIGNING-IN.md); [calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http) does it for you.

To see the use cases in a browser, start the [front end](../frontend/FRONTEND.md).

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

## Understand the scope of each reading

* **Current code:** behavior in `src/main/java`, with linked tests.
* **Lab:** one of the three course labs. You design and build a new requirement, so its classes are not in `main`.
* **Extra exercise:** optional practice, either questions about the current code or a small new requirement to build.
* **Proposal:** a possible change to the design; its classes may not exist in the code.
* **Advanced review:** an assessment of alternatives; its recommendations are not automatically in the code.

## Checkpoint

If Alice receives 1800.00 and makes 560.00 profit, which amount increases her cash balance? Explain why.

<details>

<summary>Check your answer</summary>

Cash increases by **1800.00**. The purchase cost was paid earlier; profit compares the proceeds with that historical cost.

</details>

Next: [From IAL to ISD](../architecture/LAI-TO-DSI.md) maps what you know from the Internet Applications Laboratory course (IAL in English, LAI in Catalan) to this one, Information Systems Design (ISD in English, DSI in Catalan and Spanish). Then start the [sell-stock learning path](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md).
