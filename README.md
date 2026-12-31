[![Build Status](https://github.com/alfredorueda/HexaStock/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/alfredorueda/HexaStock/actions/workflows/build.yml?query=branch%3Amain)

[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=alert_status&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=security_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=reliability_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main) [![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=alfredorueda_HexaStock&metric=sqale_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=alfredorueda_HexaStock&branch=main)

[![License](https://img.shields.io/badge/Code-Apache_2.0-blue.svg)](LICENSE) [![License: CC BY-NC 4.0](https://img.shields.io/badge/Book-CC_BY--NC_4.0-lightgrey.svg)](https://creativecommons.org/licenses/by-nc/4.0/)


# HexaStock

Learn to separate business rules from databases and HTTP by building a stock portfolio application. The example is small enough to study, but includes meaningful problems: cash balances, purchases, FIFO sales and concurrent updates. It is the project of the course Information Systems Design (ISD in English, DSI in Catalan and Spanish).

You need basic Java and unit-testing knowledge to begin. You do not need prior experience with Domain-Driven Design (DDD) or hexagonal architecture.

**[Start the learning path](doc/learning/START-HERE.md)** · **[Read the book](https://alfredo-rueda-unsain.gitbook.io/alfredo-rueda-unsain-docs)** · **[Follow a sale in nine stages](doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md)** · **[Prepare for class](#before-your-first-isd-lab)**

**Advanced reading** · [One sale, two architectures](doc/learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md). Follow Alice’s sale through the layered and hexagonal versions to see who saves the result. If you’re following the tutorial, read this after [Stage 6](doc/tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md).

## First run: business rules only

Install **JDK 25** and Git. You can run all Java tests from the command line with the included Maven wrapper or from any Java IDE with Maven support. No IDE license or separate Maven installation is required.

```bash
git clone https://github.com/alfredorueda/HexaStock.git
cd HexaStock
./mvnw -version
./mvnw test -Dgroups=fast
```

Look for `BUILD SUCCESS`. The **fast tests** cover business rules, use cases with test doubles and the architecture rules. The first run also downloads dependencies. They need no Docker, no Spring application startup and no market-data keys. The first `mvnw` command must show `Java version: 25`. If it shows another version, set `JAVA_HOME` to the folder of JDK 25.

On Windows, use `.\mvnw.cmd` in place of `./mvnw`. In PowerShell, put an option that contains a dot or a comma between double quotes, as in `"-Dtest=PortfolioTest,HoldingTest"`.

Then read [the sale requirements](doc/tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md) and [the first domain test](doc/tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md). The key question is concrete: if shares were bought at different prices, what is the cost of the shares sold?

## Before your first ISD lab

With JDK 25 installed, start Docker and run only [00 - Check my environment](doc/labs/LABS.md#public-checks) from the project root. On Windows, use `.\mvnw.cmd` in place of `./mvnw`.

```bash
./mvnw test "-Dtest=Lab1Checks,Lab2Checks#existingClientsUseFifo,Lab3Checks#anonymousRequestsNeedSignIn"
```

**All ten tests passed? You’re ready for class.** If a check fails, verify JDK 25 and Docker first.

ISD students have access to IntelliJ IDEA, so we provide [optional numbered shortcuts](doc/labs/LABS.md#public-checks) to run the same Maven commands in class. When your lab starts, [check the expected results](doc/labs/LABS.md#during-class-run-just-your-assigned-lab). On a fresh clone, Lab 1 passes all eight checks. Labs 2 and 3 each report nine failures for features you’ll build.

## Run the HTTP application

This step adds a database and a web server. Install and start Docker with Compose support first.

```bash
docker compose up -d --wait mysql
./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa,mockfinhub
```

The first command waits until MySQL is ready. The second starts the application on **http://localhost:8081**. In Windows PowerShell, write it as `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=jpa,mockfinhub"`. In an IDE, write `jpa,mockfinhub` in the *Active profiles* of the run configuration: without profiles, the application does not start.

With an empty database, the log shows two long errors, `Table ... doesn't exist`. They are harmless: Hibernate deletes the old tables before it creates the new ones. The application is ready when you read `Started HexaStockApplication`.

Send requests from your browser with [Swagger UI](http://localhost:8081/swagger-ui.html). If you use IntelliJ IDEA’s HTTP Client, you can also run [the request collection](doc/calls.http).

1. **Sign in.** `calls.http` does it by itself with its first two requests; in Swagger UI, register, sign in, copy the `accessToken`, press *Authorize* and paste it. A password needs at least 10 characters.
2. **Create a portfolio.** In Swagger UI, copy the returned `id` into the next requests. `calls.http` remembers it.
3. **Deposit** cash.
4. **Buy** shares.
5. **Sell** some of them.

The token lasts 10 minutes. When a request answers 401, sign in again. [Signing in, step by step](doc/frontend/02-SIGNING-IN.md) explains why.

The `mockfinhub` provider generates random prices. It is useful for exploration, but repeated requests are not an accounting test with a fixed expected price. Automated trading tests use a separate fixed-price adapter.

**Local database lifecycle:** the checked-in JPA configuration uses `spring.jpa.hibernate.ddl-auto=create-drop`. It recreates the application's tables at startup and drops them on a normal shutdown, user accounts included. Use this configuration with disposable learning data. Run one copy at a time: a second one stops with `Port 8081 was already in use`, but it has already deleted the tables of the first one. If that happens, stop both and start again.

Stop the application with Ctrl+C and stop the database with `docker compose stop mysql`.

## See it in the browser

![The home page of HexaStock on a computer, with the value of two portfolios, and one of the portfolios on a phone](.gitbook/assets/frontend-hero.png)

HexaStock also has a front end, made with React. It needs Node 24 (26, and 22.22 or a later 22, also work). With the application running, open another terminal:

```bash
cd frontend
npm ci
npm run dev
```

If PowerShell answers that running scripts is disabled, write `npm.cmd` in place of `npm`.

Open <http://localhost:5173> in Chrome, Edge or Firefox and create an account. For smooth prices and charts, start the application with `jpa,demomarket` instead. See [the front end](doc/frontend/FRONTEND.md) for a tour.

## Choose adapters when you are ready

An *adapter* connects application logic to a technology. Choose one persistence profile and one price-provider profile:

| Category | Profile | Purpose |
|---|---|---|
| Persistence | `jpa` | MySQL; pessimistic write locking |
| Persistence | `mongodb` | MongoDB; optimistic version checks and transaction retries |
| Price provider | `mockfinhub` | Random demonstration prices; no key |
| Price provider | `demomarket` | Demonstration prices that move smoothly; no key. The only provider with past prices |
| Price provider | `finhub` | Finnhub API; requires `FINNHUB_API_KEY` |
| Price provider | `alphaVantage` | Alpha Vantage API; requires `ALPHA_VANTAGE_API_KEY` |

For MongoDB, start `docker compose up -d --wait mongo` and use `mongodb,mockfinhub`. The bundled service configures the `rs0` replica set needed for transactions. The default URI is `mongodb://localhost:27017/hexaStock?replicaSet=rs0`; override it with the `SPRING_DATA_MONGODB_URI` environment variable if needed (it feeds the `spring.mongodb.uri` property). If you publish MongoDB on another port, use `?directConnection=true` in place of `?replicaSet=rs0`.

To try an external provider, copy `.env.example` to `.env`, replace the relevant placeholder and run `source .env` before the Maven command. The example uses `export`, so the variables reach the Java process. In Windows PowerShell, set the variable directly: `$env:FINNHUB_API_KEY = "your key"`. In an IDE, set these environment variables in the run configuration instead. `.env` is ignored by Git; keep credentials out of tracked files.

## Run the complete checks

With Docker running:

```bash
./mvnw clean verify
```

This runs the standard test suite, including Spring tests and real MySQL and MongoDB databases in containers, and writes a coverage report to `target/site/jacoco/`. Run the [lab checks](doc/labs/LABS.md#public-checks) separately because Maven skips classes ending in `Checks` by default.

Testcontainers creates the test databases; you do not need to start the Compose services for these tests. The command matches the lifecycle used by CI. If Docker discovery fails, first check `docker version`, `docker info` and the active Docker context. Investigate local socket or environment configuration before changing global Docker settings.

## Find your way through the code

A *portfolio* owns cash and holdings. A holding groups purchase lots for one ticker. A sale consumes the oldest remaining lots first: First In, First Out (FIFO).

The code is **one Maven module**, organized **by feature first** and **hexagonal inside each feature**. Everything lives under `src/main/java/io/github/alfredorueda/hexastock`:

| Package | Responsibility |
|---|---|
| [`portfolio`](src/main/java/io/github/alfredorueda/hexastock/portfolio) | Portfolios, cash, buying and selling, transaction history, and reports of holdings and of value over time. `Portfolio` is the aggregate root; `Holding` and `Lot` are child entities. |
| [`marketdata`](src/main/java/io/github/alfredorueda/hexastock/marketdata) | Stock prices from Finnhub, Alpha Vantage or one of two demonstration adapters. Other features use it only through `GetStockPriceUseCase` and `GetClosingPricesUseCase`. |
| [`identity`](src/main/java/io/github/alfredorueda/hexastock/identity) | User accounts, sessions, and the tokens that prove who is calling. |
| [`shared`](src/main/java/io/github/alfredorueda/hexastock/shared) | Small values any feature can use: `Money`, `Price`, `ShareQuantity`, `Ticker`, `UserId`. |
| [`bootstrap`](src/main/java/io/github/alfredorueda/hexastock/bootstrap) | Wires services and adapters together (the composition root). |

Inside each feature: `domain` (business rules, plain Java), `application` (use cases and the ports they need) and `adapter` (web, persistence, providers, security). Tests sit in the same packages under `src/test/java`.

ArchUnit rules check these boundaries on every build (`./mvnw test -Dgroups=architecture`). A forbidden import still compiles, because everything shares one classpath; the tests catch it and fail the build. They help preserve the design; they do not prove every business rule. See [the architecture map](doc/architecture/ARCHITECTURE-MAP.md). Coming from the Internet Applications Laboratory course (IAL in English, LAI in Catalan)? Read [From IAL to ISD](doc/architecture/LAI-TO-DSI.md).

## Continue reading

| Your next question | Read |
|---|---|
| Where should I begin? | [Beginner learning path](doc/learning/START-HERE.md) |
| How does one sale work? | [Staged sell-stock tutorial](doc/tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) |
| What do I build in the course? | [The three labs](doc/labs/LABS.md); for more practice, the optional [extra exercises](doc/extra-exercises/EXTRA-EXERCISES.md) |
| What does each business term mean? | [Domain vocabulary](doc/tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) |
| Which HTTP operations exist? | [API specification](doc/stock-portfolio-api-specification.md) and [OpenAPI](doc/openapi.yaml) |
| How can I contribute? | [Contribution guide](CONTRIBUTING.md) |
| Where is the rest of the book? | [Table of contents](SUMMARY.md) |

The implemented baseline supports user accounts, portfolios, cash movements, purchases, FIFO sales, transaction history, and reports of holdings and of value over time. Alternative lot-selection rules (Lab 2) and watchlists (Lab 3) are labs: students build them, so `main` does not contain them.

## Acknowledgments

HexaStock is a personal project I developed in my own time. My use of it has always been academic and has so far been limited to teaching at [TecnoCampus](https://www.tecnocampus.cat/).

The idea of using a stock portfolio to teach software design came from my experience as an instructor with [Neueda](https://neueda.com/). In HexaStock, students can follow the same sale through two architectures and see how each design affects the code they write and test.

I am grateful to [Francisco José Nebrera](https://www.linkedin.com/in/francisco-jose-nebrera/) and to [AGAUR](https://agaur.gencat.cat/ca/inici). The [book acknowledgments](doc/ACKNOWLEDGEMENTS.md) also recognize the colleagues and students who helped shape the project.

## License

This project uses a **dual-license model** to reflect the distinct nature of its components.

### Source Code — Apache License 2.0

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

All source code in this repository is licensed under the [Apache License, Version 2.0](LICENSE). You are free to use, modify, and distribute the software for any purpose — including learning, teaching, research, consulting, and commercial use — subject to the terms of the license. See the [LICENSE](LICENSE) and [NOTICE](NOTICE) files for details.

### Book and Editorial Content — CC BY-NC 4.0

[![License: CC BY-NC 4.0](https://licensebuttons.net/l/by-nc/4.0/88x31.png)](https://creativecommons.org/licenses/by-nc/4.0/)

This book and its editorial written content are licensed under the [Creative Commons Attribution-NonCommercial 4.0 International License (CC BY-NC 4.0)](https://creativecommons.org/licenses/by-nc/4.0/).

You may share and adapt the book for non-commercial purposes under CC BY-NC 4.0. Give appropriate credit, link to the license, indicate changes and retain notices of earlier modifications. Do not imply endorsement.

The license defines non-commercial use by its primary purpose. For commercial reuse, including commercial training or publishing, seek permission unless an exception or limitation applies. Check separate credits for third-party material.

### Why Dual Licensing?

- **Source code** is licensed under Apache License 2.0.
- **Book and editorial written content** are licensed under CC BY-NC 4.0.

This dual-license approach is intentional: the software remains open source under Apache 2.0, while the book is shared openly for learning and non-commercial educational use under Creative Commons.

## Using HexaStock? Let us know

If you would like to share how you are using HexaStock — or simply say hello — feel free to [create an issue](https://github.com/alfredorueda/HexaStock/issues). Hearing from practitioners, students, and organizations helps shape the project and is always welcome.
