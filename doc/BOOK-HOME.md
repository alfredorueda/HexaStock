# Welcome to HexaStock

HexaStock is a Java application for learning how to organize and test software. It models a small stock portfolio: create an account, add cash, buy shares and sell them. It uses this problem to teach Domain-Driven Design (DDD) and Hexagonal Architecture step by step.

## Choose Your Starting Point

* **New to architecture or financial examples?** Begin with [Your First Steps](learning/START-HERE.md).
* **Ready to follow a complete use case?** Work through the [Sell Stock learning path](tutorial/sellStocks/SELL-STOCK-TUTORIAL.md), one stage at a time.
* **Looking for a particular decision?** Use the supporting chapters below or the [architecture decision records](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/README.md).
* **Setting up the application?** Use the repository [README](https://github.com/alfredorueda/HexaStock/blob/main/README.md).

Read the book next to the [source repository](https://github.com/alfredorueda/HexaStock). The first exercises need only plain Java and JUnit.

***

## A route for each learning stage

| Starting point | Suggested route | Outcome |
|---|---|---|
| First Java/domain exercise | First Steps → sell stages 1–3 | Calculate and test FIFO without infrastructure |
| First complete application | Sell stages 4–9 → API reference | Trace HTTP, ports, persistence, and failures |
| Coming from LAI | [From LAI to DSI](architecture/LAI-TO-DSI.md) → [architecture map](architecture/ARCHITECTURE-MAP.md) → [guard the boundaries](learning/LESSON-GUARD-THE-BOUNDARIES.md) | Map layers you know to ports and adapters |
| Architecture course | Architecture map → DDD boundaries → dependency inversion → testing | Explain and verify responsibilities |
| Advanced design | Concurrency → reporting → domain review | Compare alternatives with evidence |
| Independent practice | Lot-policy exercise or proposed watchlists | Extend one requirement at a time |

Teachers: see the [teaching program](architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM.md). After the first worked example, compare styles in the [DDD/Hexagonal/Onion/Clean comparison](architecture/DDD-HEXAGONAL-ONION-CLEAN-COMPARATIVE-STUDY.md).

## Supporting Chapters

* [Rich vs Anemic Domain Model](tutorial/richVsAnemicDomainModel/RICH_VS_ANEMIC_DOMAIN_MODEL_TUTORIAL.md) — Where rules live, with a settlement extension.
* [Dependency Inversion in Stock Selling](tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md) — The sale through ports and adapters.
* [Concurrency Control: Pessimistic Locking and Optimistic Concurrency](tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md) — Pessimistic locking (JPA/MySQL) and optimistic retries (MongoDB).
* [DDD Portfolio and Transactions](<DDD Portfolio and Transactions.md>) — Why Portfolio and Transaction are separate aggregates.
* [Remove Lots with Zero Remaining Quantity](<Remove Lots with Zero Remaining Quantity from Portfolio Aggregate.md>) — Keep or prune fully consumed lots?
* [Holdings Performance at Scale](tutorial/portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md) — Four reporting strategies, from in-memory to CQRS.
* [Watchlists & Market Sentinel](tutorial/watchlists/WATCHLISTS-MARKET-SENTINEL.md) — A proposed extension for automated market monitoring.
* [Lot Selection Strategies — DDD Hexagonal Exercise](tutorial/DDD-Hexagonal-exercise.md) — Lot policies beyond FIFO, with the Strategy pattern.

***

## Featured: Specification-Driven Development with AI

Read this advanced chapter once you can tell a requirement from a test and from implementation code.

* [Specification-Driven Development with AI](tutorial/specificationDrivenAI/SPECIFICATION-DRIVEN-DEVELOPMENT-WITH-AI.md)

***

## Technical Review

* [Review the domain and architecture](domain-review/DDD-REVIEW-PERSONAL-INVESTMENT-PORTFOLIO.md) — Assesses the domain model, aggregates and hexagonal boundaries.

***

## API and Specifications

* [Stock Portfolio API Specification](stock-portfolio-api-specification.md) — One page per baseline use case, with examples, error mapping and limits.
* [Gherkin Feature Files](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/sell-stocks.feature) — Readable specifications linked to executable JUnit tests.

***

## How to Read the Technical Chapters

On a small screen, use the full-size link below a diagram to read its labels.

A chapter may describe the current code, an exercise or proposal, or a review of alternatives. [Start Here](learning/START-HERE.md#understand-the-scope-of-each-reading) shows how to tell them apart.

***

## License

This project uses a dual-license model.

* **Source code** is licensed under [Apache License 2.0](legal/LICENSE.md).
* **Book and editorial written content** are licensed under [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).

[![License: CC BY-NC 4.0](https://licensebuttons.net/l/by-nc/4.0/88x31.png)](https://creativecommons.org/licenses/by-nc/4.0/)

You are welcome to read, share, and adapt this material for non-commercial purposes, provided that appropriate credit is given. For commercial use, including commercial training, paid courses, corporate programs, commercial publishing, or reuse within paid products or services, prior permission is required.

See the [Licensing](legal/LICENSE.md) page for full details.
