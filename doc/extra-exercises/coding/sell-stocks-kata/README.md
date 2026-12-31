# Sell stocks kata: build the hexagon step by step

> **Optional coding exercise.** The course has [three labs](../../../labs/LABS.md). This kata is one of the [extra exercises](../../EXTRA-EXERCISES.md), for students who want more depth.

In this kata you build one small application, a portfolio that sells shares with FIFO cost basis, in four exercises. You start with the domain in plain Java and finish with a REST API, a database and two sales at the same moment. Every exercise grows the same project and adds one architecture idea.

![Four exercises, from the inside out: the domain, a hexagon of ports, real adapters, then two sales at once](../../../../.gitbook/assets/kata-four-exercises.png)

[Open the full-size roadmap (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/extra-exercises/coding/sell-stocks-kata/diagrams/Rendered/kata-four-exercises.svg)

| Exercise | You build | Architecture idea |
|---|---|---|
| [1. Model the sale](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-1-self-paced-assignment.pdf) | The `Portfolio` aggregate, its value objects and exceptions, one test per acceptance criterion. Then buying. | The rules live inside the aggregate. The domain has no framework. |
| [2. Put a hexagon around it](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-2-self-paced-assignment.pdf) | Use-case interfaces, an application service, two outbound ports and two in-memory adapters. ArchUnit rules. | Dependency inversion: the core owns its ports. |
| [3. Plug in the web and the database](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-3-self-paced-assignment.pdf) | Spring Boot 4, a REST adapter, a JPA adapter on H2, the wiring, one contract test for two adapters. | Adapters translate. You swap one and the core does not move. |
| [4. Two sales at the same time](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-4-self-paced-assignment.pdf) | A test with two threads, one transaction per use case, a lock when the portfolio loads. | The aggregate is the unit of consistency and of locking. |

Each exercise takes a first session of 2 h plus 2 to 5 more hours. Exercise 3 is the longest. The first page of each exercise gives its estimate.

{% hint style="info" %}

**When to start.** Exercise 1 fits after [Sell stages 1–3](../../../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md), the domain. Exercises 2 to 4 use ports, adapters and transactions, so read [Sell stages 4–9](../../../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) first.

{% endhint %}

## Inputs

The requirements are two files: the [sell-stocks specification](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/sell-stocks-spec.md), with the acceptance criteria AC-01 to AC-24, and its [class diagram](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/domain-class-diagram.puml). Exercise 1 turns them into code. Exercises 2 to 4 keep every rule and build around it.

![The domain of the kata: Portfolio, Holding and Lot, with their value objects](../../../../.gitbook/assets/kata-domain-class-diagram.png)

[Open the full-size class diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/domain-class-diagram.svg)

A `+` marks a public method and a `~` a package-private one. Only classes of the same package may call the `~` methods: `Portfolio` calls `Holding`, and `Holding` calls `Lot`.

## Platform

* Java 25, Maven (with the wrapper, `./mvnw`), JUnit Jupiter 6, AssertJ and ArchUnit.
* Spring Boot 4.2.1 and an H2 database from Exercise 3 on.
* Package root: `cat.tecnocampus.sellstocks`.

## How to hand in

* **One Git repository** for the whole kata. Every exercise continues in the same project.
* **One tag per exercise:** `ex1`, `ex2`, `ex3`, `ex4`.
* **A green build** on each tagged commit: `./mvnw -B -ntp verify`.
* **A `README.md` that grows** with each exercise. It holds the table from criteria to tests and your BUY rows (Exercise 1), the architecture rules the build checks (2, then 8, 13 and 16) with how you proved each one fails (from Exercise 2 on), and the evidence of the race and its fix (Exercise 4).

## Where the kata meets HexaStock

Compare your package structure with HexaStock's `portfolio` feature. The kata uses a smaller set of packages.

| In the kata (`cat.tecnocampus.sellstocks`) | In HexaStock (`io.github.alfredorueda.hexastock`) |
|---|---|
| `portfolio.domain`: `Portfolio`, `Holding`, `Lot`, `SellResult` | `portfolio.domain` |
| `portfolio.domain`: `Money`, `Price`, `ShareQuantity`, `Ticker` | `shared.domain` |
| `portfolio.application.port.in`: one interface per use case | `portfolio.application.port.in`: use cases in small groups |
| `portfolio.application.port.out`: `PortfolioPort`, `StockPriceProviderPort` | `portfolio.application.port.out.PortfolioPort`; `StockPriceProviderPort` belongs to the `marketdata` feature |
| `portfolio.application.service.PortfolioService` | `portfolio.application.service`: one service per group |
| `portfolio.adapter.in.web` | `portfolio.adapter.in.web` |
| `portfolio.adapter.out.jpa` | `portfolio.adapter.out.persistence.jpa`, plus a MongoDB adapter for the same port |
| `portfolio.adapter.out.memory` and `adapter.out.price` | no in-memory adapter: service tests use Mockito mocks; prices come from `marketdata.adapter.out.provider` |
| `bootstrap.SpringAppConfig` | `bootstrap.SpringAppConfig` |

HexaStock's own ArchUnit rules live in [`ArchitectureRules.java`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java). Some numbers differ from yours: your Rule 3 is its Rule 4 and your Rule 4 is its Rule 3. Your Rules 9, 10, 12 and 13 are close to its Rules 5, 6b, 13 and 7.

**One difference in the rules.** In the kata, selling the last share of a ticker removes the holding (AC-22). In HexaStock the empty holding stays in the portfolio; only its empty lots go.

## Next

* [Trace a sale through both versions](../../../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md): the same sale in HexaStock and in its layered twin. Exercise 3 asks you to compare.
* [Stage 7: protect consistency](../../../tutorial/sellStocks/SELL-STOCK-07-CONSISTENCY.md) and [Concurrency: locks and retries](../../../tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md), after Exercise 4.
* [Architecture map](../../../architecture/ARCHITECTURE-MAP.md): HexaStock's features, ports and the rules its build checks.

<details>

<summary>For maintainers: rebuild the PDFs and the roadmap</summary>

The PDFs are built from Markdown. To change one, edit [the sources](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/source/README.md) and run `render.sh`. The roadmap above comes from `diagrams/kata-four-exercises.puml`; after you render it, copy the PNG to `.gitbook/assets/`.

</details>
