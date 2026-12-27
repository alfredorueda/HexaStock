## This is the layered teaching branch

Welcome! This branch, `teaching/lai-to-dsi-layered`, is **the same HexaStock written in the layered style you used in the Internet Applications Laboratory course (IAL in English, LAI in Catalan)**. Inside each feature you will find `web`, `application`, `domain` and `persistence`, and the domain classes are rich JPA entities. The business rules are the same as on `main`. `main` has grown since: it also has users who sign in, past prices and a front end, so its requests carry an access token. This branch stops before them.

The hexagonal version, and the book that explains it, live on **[`main`](https://github.com/alfredorueda/HexaStock)**. Open both and compare the same use case: [TEACHING-BRANCH.md](TEACHING-BRANCH.md) maps every class on `main` to its counterpart here.

```text
portfolio      web, application, domain, persistence      portfolios, cash, buying, selling (FIFO), history, reports
marketdata     web, application, domain, infrastructure   stock prices from Finnhub, Alpha Vantage or a mock, with a cache
shared         domain, application, persistence, web      Money, Price, ShareQuantity, Ticker and their JPA converters
configuration                                             Spring setup: the quote cache and the retry aspect
```

Run it with the same commands as on `main`, minus the database profile. This branch only has MySQL, so there is no `mongodb` (or `jpa`) profile: you only choose the price provider.

```bash
git clone -b teaching/lai-to-dsi-layered https://github.com/alfredorueda/HexaStock.git
cd HexaStock                     # already cloned main? run: git switch teaching/lai-to-dsi-layered
./mvnw test -Dgroups=fast        # business rules and architecture, no Docker
docker compose up -d mysql
./mvnw spring-boot:run -Dspring-boot.run.profiles=mockfinhub
```

The application starts on http://localhost:8081. The book describes `main`: read it on [GitBook](https://alfredo-rueda-unsain.gitbook.io/alfredo-rueda-unsain-docs) or on `main`. The copy under `doc/` on this branch is not kept up to date.

**[Back to `main`](https://github.com/alfredorueda/HexaStock)**

---

[![Build Status](https://github.com/alfredorueda/HexaStock/actions/workflows/build.yml/badge.svg?branch=teaching/lai-to-dsi-layered)](https://github.com/alfredorueda/HexaStock/actions/workflows/build.yml?query=branch%3Ateaching%2Flai-to-dsi-layered)

[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=alert_status&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=security_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=reliability_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=sqale_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main)

[![License](https://img.shields.io/badge/Code-Apache_2.0-blue.svg)](LICENSE) [![License: CC BY-NC 4.0](https://img.shields.io/badge/Book-CC_BY--NC_4.0-lightgrey.svg)](https://creativecommons.org/licenses/by-nc/4.0/)


# HexaStock

Build a stock portfolio application in the layered style you know from IAL, with the business rules in rich JPA entities, and compare it with the hexagonal version on `main`, which keeps those rules apart from databases and HTTP. The example is small enough to study, but includes meaningful problems: cash balances, purchases, FIFO sales and concurrent updates.

You need basic Java and unit-testing knowledge to begin. You do not need prior experience with Domain-Driven Design (DDD) or hexagonal architecture.

**[Start the learning path](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/START-HERE.md)** · **[Read the book](https://alfredo-rueda-unsain.gitbook.io/alfredo-rueda-unsain-docs)** · **[Follow a sale in nine stages](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md)**

## First run: business rules only

Install **JDK 25** and Git. Use the included Maven wrapper; a separate Maven installation and a paid IDE are unnecessary.

```bash
git clone -b teaching/lai-to-dsi-layered https://github.com/alfredorueda/HexaStock.git
cd HexaStock
java -version
./mvnw test -Dgroups=fast
```

Expected result: `BUILD SUCCESS` with about 250 tests in under a minute. These are the **fast tests**: business rules on the entities, services with mocked repositories, and the architecture rules. They need no Docker, no Spring application startup and no market-data keys. On Windows, use `mvnw.cmd` in place of `./mvnw`.

Then read [the sale requirements](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) and [the first domain test](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) in the book on `main`. The key question is concrete: if shares were bought at different prices, what is the cost of the shares sold?

## Run the HTTP application

This step adds a database and a web server. Install and start Docker with Compose support first.

```bash
docker compose up -d mysql
./mvnw spring-boot:run -Dspring-boot.run.profiles=mockfinhub
```

Wait until MySQL is ready before starting the application. The second command starts the application on **http://localhost:8081**.

Open [Swagger UI](http://localhost:8081/swagger-ui.html), or use [the HTTP request collection](doc/calls.http). Create a portfolio, deposit cash, buy shares and then sell some of them. Copy the returned portfolio ID into subsequent requests.

The `mockfinhub` provider generates random prices. It is useful for exploration, but repeated requests are not an accounting test with a fixed expected price. Automated trading tests use a separate fixed-price test provider.

**Local database lifecycle:** the checked-in JPA configuration uses `spring.jpa.hibernate.ddl-auto=create-drop`. It recreates the application's tables at startup and drops them on a normal shutdown. Use this configuration with disposable learning data.

Stop the application with Ctrl+C and stop the database with `docker compose stop mysql`.

## Choose a price provider when you are ready

A *price provider* fetches stock prices from a market-data service. Choose one with a Spring profile:

| Profile | Purpose |
|---|---|
| `mockfinhub` | Random demonstration prices; no key |
| `finhub` | Finnhub API; requires `FINNHUB_API_KEY` |
| `alphaVantage` | Alpha Vantage API; requires `ALPHA_VANTAGE_API_KEY` |

There is no persistence profile on this branch: it always uses MySQL, and the services lock a portfolio's row before they change it. (On `main` you can also choose MongoDB.)

To try an external provider, copy `.env.example` to `.env`, replace the relevant placeholder and run `source .env` before the Maven command. The example uses `export`, so the variables reach the Java process. In an IDE, set these environment variables in the run configuration instead. `.env` is ignored by Git; keep credentials out of tracked files.

## Run the complete checks

With Docker running:

```bash
./mvnw clean verify
```

This runs all the tests (about 330), including Spring tests and a real MySQL database in a container, and writes a coverage report to `target/site/jacoco/`. Testcontainers creates the test database; you do not need to start the Compose service for these tests. The command matches the lifecycle used by CI. If Docker discovery fails, first check `docker version`, `docker info` and the active Docker context. Investigate local socket or environment configuration before changing global Docker settings.

## Find your way through the code

A *portfolio* owns cash and holdings. A holding groups purchase lots for one ticker. A sale consumes the oldest remaining lots first: First In, First Out (FIFO).

The code is **one Maven module**, organized **by feature first** and **in layers inside each feature**, as in IAL. Everything lives under `src/main/java/io/github/alfredorueda/hexastock`:

| Package | Responsibility |
|---|---|
| [`portfolio`](src/main/java/io/github/alfredorueda/hexastock/portfolio) | Portfolios, cash, buying and selling, transaction history and holdings reports. `Portfolio` is the aggregate root; `Holding` and `Lot` are child entities. |
| [`marketdata`](src/main/java/io/github/alfredorueda/hexastock/marketdata) | Stock quotes from Finnhub, Alpha Vantage or a demonstration provider. Other features use it only through `StockPriceService`. |
| [`shared`](src/main/java/io/github/alfredorueda/hexastock/shared) | Small values any feature can use (`Money`, `Price`, `ShareQuantity`, `Ticker`), the JPA converters that store them, and the shared error handling. |
| [`configuration`](src/main/java/io/github/alfredorueda/hexastock/configuration) | Spring setup, as in IAL's `configuration` package: switches on the quote cache and retries a write that hit a database conflict. |

Inside each feature: `web` (controllers and request records), `application` (services that coordinate a use case and own its transaction, plus response records), `domain` (rich JPA entities that enforce the business rules) and `persistence` (Spring Data repositories). `marketdata` has `infrastructure` in place of `persistence`, because its prices come from an HTTP API, not from our database. IAL uses the same name for that kind of code (`account/infrastructure`), and `StockPriceProvider` follows the shape of IAL's `PaymentProvider` and `RestPaymentProvider`. Tests sit in the same packages under `src/test/java`.

ArchUnit rules check these boundaries on every build (`./mvnw test -Dgroups=architecture`); they are listed in [`ArchitectureRules`](src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java). A forbidden import still compiles, because everything shares one classpath; the tests catch it and fail the build. They help preserve the design; they do not prove every business rule. Coming from IAL? Read [TEACHING-BRANCH.md](TEACHING-BRANCH.md) to see how this code maps to the hexagonal version, then [From IAL to ISD](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/LAI-TO-DSI.md) (ISD: Information Systems Design).

## Continue reading

| Your next question | Read |
|---|---|
| Where should I begin? | [Beginner learning path](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/START-HERE.md) |
| How does one sale work? | [Staged sell-stock tutorial](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) |
| What does each business term mean? | [Domain vocabulary](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) |
| Which HTTP operations exist? | [API specification](https://github.com/alfredorueda/HexaStock/blob/main/doc/stock-portfolio-api-specification.md) and [OpenAPI](doc/openapi.yaml) |
| How can I contribute? | [Contribution guide](CONTRIBUTING.md) |
| Where is the rest of the book? | [Table of contents](https://github.com/alfredorueda/HexaStock/blob/main/SUMMARY.md) |
| How does this branch differ from `main`? | [The layered teaching branch](TEACHING-BRANCH.md) |

The book describes the hexagonal version on `main`, so the links above open it there. The business rules and the HTTP API are the same here, but class and package names differ; use [TEACHING-BRANCH.md](TEACHING-BRANCH.md) to translate. The copy under `doc/` on this branch is not kept up to date.

The implemented baseline supports portfolios, cash movements, purchases, FIFO sales, transaction history and holdings reports. Watchlists, settlement, fees and alternative lot-selection rules appear in advanced design material or exercises; they are not all implemented features of `main` or of this branch.

## Acknowledgments

The pedagogical idea behind HexaStock — building a financial portfolio system as a Project-Based Learning experience — was first encountered during software engineering training engagements delivered in collaboration with [Neueda](https://neueda.com/), where the author works as an instructor for major international financial institutions. That experience inspired the later creation and expansion of HexaStock as a dedicated open-source project focused on Hexagonal Architecture and Domain-Driven Design.

A special acknowledgment goes to [Agència de Gestió d'Ajuts Universitaris i de Recerca (AGAUR)](https://agaur.gencat.cat/ca/inici), part of the Public Administration of Catalonia, where HexaStock was first formally adopted for institutional training.

Particular thanks to [Francisco José Nebrera](https://www.linkedin.com/in/francisco-jose-nebrera/), whose initiative led to that first organizational implementation.

The project was later open-sourced and continues to evolve. Until December 2026, its Java packages carried the prefix `cat.gencat.agaur.hexastock`, which reflected that early institutional context.

## License

This project uses a **dual-license model** to reflect the distinct nature of its components.

### Source Code — Apache License 2.0

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

All source code in this repository is licensed under the [Apache License, Version 2.0](LICENSE). You are free to use, modify, and distribute the software for any purpose — including learning, teaching, research, consulting, and commercial use — subject to the terms of the license. See the [LICENSE](LICENSE) and [NOTICE](NOTICE) files for details.

### Book and Editorial Content — CC BY-NC 4.0

[![License: CC BY-NC 4.0](https://licensebuttons.net/l/by-nc/4.0/88x31.png)](https://creativecommons.org/licenses/by-nc/4.0/)

This book and its editorial written content are licensed under the [Creative Commons Attribution-NonCommercial 4.0 International License (CC BY-NC 4.0)](https://creativecommons.org/licenses/by-nc/4.0/).

You are welcome to read, share, and adapt this material for non-commercial purposes, provided that appropriate credit is given.

For commercial use, including commercial training, paid courses, corporate programs, commercial publishing, or reuse within paid products or services, prior permission is required.

### Why Dual Licensing?

- **Source code** is licensed under Apache License 2.0.
- **Book and editorial written content** are licensed under CC BY-NC 4.0.

This dual-license approach is intentional: the software remains open source under Apache 2.0, while the book is shared openly for learning and non-commercial educational use under Creative Commons.

> If you use HexaStock in a university course, a corporate training programme, a consulting engagement, or as the foundation for your own project, the author would genuinely appreciate hearing about it. A quick note — an issue, a discussion, or a message — goes a long way and helps the project grow in the right directions. **This is a courtesy invitation, not a legal requirement.**

## Using HexaStock? Let us know

If you would like to share how you are using HexaStock — or simply say hello — feel free to [open a discussion](https://github.com/alfredorueda/HexaStock/discussions) or [create an issue](https://github.com/alfredorueda/HexaStock/issues). Hearing from practitioners, students, and organisations helps shape the project and is always welcome.
