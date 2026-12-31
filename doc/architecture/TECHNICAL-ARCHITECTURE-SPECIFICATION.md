# Technical architecture: a guided reference

HexaStock is an educational portfolio application. It demonstrates a rich domain model, ports and adapters, two persistence implementations and automated checks. It is not a complete brokerage platform: users are part of the baseline, but fees, orders to a real market and production operations are not.

The code is one Maven module (Java 25, Spring Boot 4.2.1). Packages are organized by feature first (`portfolio`, `marketdata`, `identity`), with a hexagon inside each feature. Next to the features sit the `shared` package and the `bootstrap` package, which wires everything together. See [ADR-017](adr/ADR-017-feature-first-packages-in-one-maven-module.md), [ADR-018](adr/ADR-018-java-25-and-spring-boot-4.md) and [ADR-019](adr/ADR-019-users-in-their-own-feature.md).

This reference describes **`main`**. The labs, the extra exercises and the design proposals elsewhere in the book describe work to build, not additional runtime capabilities. For a first encounter, start with [one sale in nine stages](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md).

## Read in three passes

<table data-view="cards">
<thead>
<tr>
<th></th>
<th></th>
<th></th>
<th data-hidden data-card-target data-type="content-ref"></th>
</tr>
</thead>
<tbody>
<tr>
<td><strong>1. Architecture map</strong></td>
<td>Where does a business rule belong?</td>
<td>Check: locate FIFO without opening a controller or repository.</td>
<td><a href="ARCHITECTURE-MAP.md">ARCHITECTURE-MAP.md</a></td>
</tr>
<tr>
<td><strong>2. Runtime and verification</strong></td>
<td>What makes an operation atomic?</td>
<td>Check: separate a transaction, a lock and a retry.</td>
<td><a href="RUNTIME-AND-VERIFICATION.md">RUNTIME-AND-VERIFICATION.md</a></td>
</tr>
<tr>
<td><strong>3. Decision records</strong></td>
<td>Why were these choices made?</td>
<td>Check: explain one benefit and one cost of a chosen design.</td>
<td><a href="adr/README.md">adr/README.md</a></td>
</tr>
</tbody>
</table>

Stop after each pass. No database setup is necessary to understand the first map or run domain tests.

## Different artifacts answer different questions

| Artifact | Role | Limit |
|---|---|---|
| [Behavioral scenarios](../tutorial/README.md) | Examples of required behavior | Feature files are documents, not Cucumber executions. |
| [API reference](../stock-portfolio-api-specification.md) and [OpenAPI](https://github.com/alfredorueda/HexaStock/blob/main/doc/openapi.yaml) | HTTP requests, responses and errors | Maintained separately from generated SpringDoc output. `OpenApiContractTest` compares paths and response codes; the bodies can still drift. |
| [Diagrams](../tutorial/sellStocks/diagrams/README.md) | Explain structure and execution | Diagrams do not execute or enforce the architecture. |
| [ADRs](adr/README.md) | Record decisions and consequences | Alternatives are analysis, not necessarily measured experiments. |
| [Tests](../tutorial/TESTING-STRATEGY.md) | Check selected properties | Passing tests do not prove every possible input, race or architectural rule. |

`@SpecificationRef` links a test to a scenario identifier. Review its assertions as well as the annotation: metadata alone does not establish coverage.

## Domain scope and limits

The baseline registers users and signs them in, creates portfolios, changes cash, buys and sells whole shares, records transactions, looks up prices, and reports holdings performance and value over time. Each portfolio belongs to one user, and only that user can see or change it: see [signing in, step by step](../frontend/02-SIGNING-IN.md). FIFO consumes the oldest lots, deleting depleted lots while retaining an empty holding. Historical transactions are stored separately from the live portfolio graph.

Money is interpreted as USD; there is no currency-conversion model. Amounts use decimal arithmetic, with operation-specific validation and rounding. The build enforces the aggregate boundary: the business methods that change a `Holding` or a `Lot` are package-private, and ArchUnit rule 13 leaves the public rebuild methods to the persistence adapters. See [the consistency boundary](aggregates/01-CONSISTENCY-BOUNDARY.md).

The API currently accepts a transaction `type` parameter without applying it. Both reports read the full transaction history. Provider failures are not silently converted into successful zero-price reports. These are material behaviors, described in [the operation pages](../stock-portfolio-api-specification.md).

## Extension backlog

Useful future decisions include e-mail confirmation and password recovery, API versioning, migration-managed schemas, request idempotency, explicit event delivery, bounded reporting queries and deployment operations. Watchlists are [Lab 3](../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md), built by each team. A proposed change should identify its scenario, affected port, tests and operational consequences before being treated as part of the baseline.

A new feature, such as a watchlist, gets its own package (`watchlist/` with `domain`, `application` and `adapter` layers). Add it on purpose to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`; rules 9 and 10 check new features automatically. See [the architecture map](ARCHITECTURE-MAP.md).

For setup use [the project README](https://github.com/alfredorueda/HexaStock/blob/main/README.md); for contribution checks use [CONTRIBUTING](https://github.com/alfredorueda/HexaStock/blob/main/CONTRIBUTING.md). Those guides are the maintained source for commands, rather than duplicated setup instructions here.
