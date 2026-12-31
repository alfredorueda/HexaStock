# Architecture learning program: executive overview

HexaStock is a practical teaching environment for Domain-Driven Design and ports and adapters. The program helps students and engineering teams explain business rules, trace dependencies, test behavior and evaluate changes using evidence from a working Java application.

## Audience and entry point

Participants should know basic Java, unit tests and HTTP. They can begin with the domain lessons, without Docker or external API keys. [Start Here](../learning/START-HERE.md) provides a gentler route for students encountering the architecture for the first time.

## What participants produce

- A traced sale, with business rules distinguished from orchestration and persistence.
- Tests linked to concrete acceptance examples.
- A small extension with an explicit port contract and verification evidence, such as [Lab 1 · A new price provider](../labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) or [Lab 2 · Lot selection policies](../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md).
- A short design decision explaining benefits, costs and limits.

![Six sessions: describe a rule, test it, trace a use case, compare persistence, extend behavior, review a trade-off; each ends with something to hand in](../../.gitbook/assets/arch-program-roadmap.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-program-roadmap.svg)

The sequence starts with one domain rule, then crosses HTTP and persistence boundaries. Concurrency and reporting projections come later. Instructors can select sessions independently once prerequisites are met.

## What the repository demonstrates

The baseline is one Maven module on Java 25 and Spring Boot 4, organized by feature first (`portfolio`, `marketdata`, `identity`) with a hexagon inside each feature, plus the `shared` package and the `bootstrap` wiring package. It includes FIFO trading, a rich domain model, user accounts, JPA and MongoDB adapters, quote providers, a [React front end](../frontend/FRONTEND.md), behavioral specifications, OpenAPI documentation, unit and integration tests, and ArchUnit architecture rules. See the [architecture map](ARCHITECTURE-MAP.md) and [From IAL to ISD](LAI-TO-DSI.md) (ISD: Information Systems Design). OpenAPI is maintained alongside code; automatic contract-first generation is not configured.

This is an educational reference, not evidence of production certification or a guaranteed organizational return. Production adoption would need additional decisions about e-mail confirmation and password recovery, data migrations, idempotency, operations and deployment. Watchlists ([Lab 3](../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md)) and a gRPC adapter are work for students to build; `main` does not contain them.

## Assessing learning

Evaluate whether participants can explain an invariant, locate its implementation, select a meaningful test and justify a boundary. A passing build supports that assessment but does not replace it. Team outcomes such as onboarding time or change failure rate require local measurement; they are not guaranteed by an architectural label.

See [the program and session deliverables](ARCHITECTURE-TRANSFORMATION-PROGRAM.md) for a concrete teaching sequence.
