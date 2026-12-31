---
description: Deeper readings, a source map and the bibliography for the Sell Stock tutorial.
---

# References and Further Reading

This page is optional. Return to the [learning path](SELL-STOCK-TUTORIAL.md) to continue the staged tutorial. The bibliography below preserves the original tutorial's sources; the stages link directly to current implementation evidence where behavior matters.

## Choose a deeper topic

| Topic | Reading |
| --- | --- |
| Domain vocabulary | [Ubiquitous Language](UBIQUITOUS-LANGUAGE.md) |
| Aggregate boundaries | [Portfolio and Transactions](<../../DDD Portfolio and Transactions.md>) |
| Depleted lots | [Removing empty lots](<../../Remove Lots with Zero Remaining Quantity from Portfolio Aggregate.md>) |
| Ports and dependencies | [Dependency Inversion](../DEPENDENCY-INVERSION-STOCK-SELLING.md) |
| Concurrency | [Pessimistic locking and optimistic concurrency](../CONCURRENCY-PESSIMISTIC-LOCKING.md) |
| Testing | [Testing Strategy](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/TESTING-STRATEGY.md) |
| Reporting scale | [Holdings Performance at Scale](../portfolioReporting/HOLDINGS-PERFORMANCE-AT-SCALE.md) |
| Additional features | [Lab 3 · Watchlists and Market Sentinel](../../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md) |
| Alternative lot policies | [Lab 2 · Lot selection policies](../../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md) |
| Architecture origins | [Reference sources and diagrams](HEXAGONAL-ARCHITECTURE-REFERENCE-DIAGRAMS.md) |

Some companion studies introduce extensions or alternative implementations. Use the code under `src/main/java` to distinguish implemented behavior from a lab, an exercise or a proposal.

## Source map

All links below target `main`. The code is one Maven module, organized by feature first (`portfolio`, `marketdata`, `identity`), plus the `shared` package and the `bootstrap` wiring package. Package names are relative to `io.github.alfredorueda.hexastock`. The [architecture map](../../architecture/ARCHITECTURE-MAP.md) explains the layout.

| Concern | Package |
| --- | --- |
| Aggregate, holding, lot and sale result | `portfolio.domain` |
| Money, price, quantity, ticker and user id | `shared.domain` |
| Market quote (`StockPrice`) | `marketdata.domain` |
| Transaction history | `portfolio.domain.transaction` |
| Use cases and ports | `portfolio.application.service`, `portfolio.application.port.in`, `portfolio.application.port.out` |
| Price use case used by the sale | `marketdata.application.port.in` (`GetStockPriceUseCase`) |
| HTTP | `portfolio.adapter.in.web`, `marketdata.adapter.in.web`, `shared.adapter.in.web` (errors for invalid values) |
| Relational storage | `portfolio.adapter.out.persistence.jpa` |
| Document storage | `portfolio.adapter.out.persistence.mongodb` |
| Quote providers | `marketdata.adapter.out.provider` |
| Users and sessions | `identity` |
| Application wiring, security and retry aspect | `bootstrap` |

* [Domain scenario tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/PortfolioTest.java)
* [Holding algorithm tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/HoldingTest.java)
* [Domain traceability annotation](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/SpecificationRef.java)
* [HTTP test base](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/AbstractPortfolioRestIntegrationTest.java)
* [Trading integration tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioTradingRestIntegrationTest.java)
* [Missing-portfolio integration tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioErrorHandlingRestIntegrationTest.java)
* [Architecture rules](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java)

## Toolchain in context

| Tool | Role |
| --- | --- |
| Java 25, Maven wrapper | Compile the single-module application and run checks |
| Spring Boot 4.2 | Compose adapters and services; host HTTP and transaction infrastructure |
| JUnit 6, REST Assured | Check domain behavior and HTTP contracts |
| Testcontainers | Supply real databases for integration and adapter tests |
| ArchUnit | Check the architecture rules listed in the [architecture map](../../architecture/ARCHITECTURE-MAP.md) |
| Hibernate / MySQL, Spring Data MongoDB | Alternative persistence implementations |
| SpringDoc | Generate OpenAPI documentation from controller metadata |
| Gherkin and `@SpecificationRef` | Link readable scenarios to JUnit tests |
| PlantUML | Maintain versionable diagram sources and render SVG/PNG assets |
| JaCoCo, GitHub Actions | Instrument tests and run the build in CI |

Diagram source files, rendering commands and asset maintenance are documented in the [diagram guide](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/README.md).

The API behavior is specified in project documents; SpringDoc generates the runtime OpenAPI description. This tutorial does not claim that controllers are generated from an OpenAPI contract. Inspect the build and workflow files for exact versions and reporting configuration.

## Bibliography


### Foundational Works

* Berenson, H., Bernstein, P. A., Gray, J., Melton, J., O’Neil, E., and O’Neil, P. "A Critique of ANSI SQL Isolation Levels." _Proceedings of the 1995 ACM SIGMOD International Conference on Management of Data_, 1995.
* Cockburn, Alistair. "Hexagonal Architecture (Ports and Adapters)." _alistair.cockburn.us_, 2005. <https://alistair.cockburn.us/hexagonal-architecture/>
* Cohn, Mike. _Succeeding with Agile: Software Development Using Scrum._ Addison-Wesley, 2009. (Source of the test-pyramid model.)
* Evans, Eric. _Domain-Driven Design: Tackling Complexity in the Heart of Software._ Addison-Wesley, 2003.
* Evans, Eric. [_Domain-Driven Design Reference: Definitions and Pattern Summaries._](https://www.domainlanguage.com/wp-content/uploads/2016/05/DDD_Reference_2015-03.pdf) Domain Language, 2015. See pp. 10, 16 and 31 for layered architecture, aggregates and Shared Kernel.
* Fowler, Martin. _Patterns of Enterprise Application Architecture._ Addison-Wesley, 2002. (Unit of Work, Repository, Domain Model, Data Mapper.)
* Fowler, Martin. "AnemicDomainModel." _martinfowler.com_, 2003. <https://martinfowler.com/bliki/AnemicDomainModel.html>
* Fowler, Martin. "Ubiquitous Language." _martinfowler.com_, 2006. <https://martinfowler.com/bliki/UbiquitousLanguage.html>
* Fowler, Martin. _Refactoring: Improving the Design of Existing Code._ 2nd ed., Addison-Wesley, 2018. (Primitive Obsession code smell.)
* Gray, Jim and Reuter, Andreas. _Transaction Processing: Concepts and Techniques._ Morgan Kaufmann, 1993.
* Haerder, Theo and Reuter, Andreas. "Principles of Transaction-Oriented Database Recovery." _ACM Computing Surveys_, 15(4):287–317, December 1983. (Original statement of the ACID properties.)
* Hombergs, Tom. _Get Your Hands Dirty on Clean Architecture._ Packt Publishing, 2019. Reference implementation: [BuckPal](https://github.com/thombergs/buckpal).
* Graça, Herberto. "DDD, Hexagonal, Onion, Clean, CQRS, … How I Put It All Together." _herbertograca.com_, 2017. <https://herbertograca.com/2017/11/16/explicit-architecture-01-ddd-hexagonal-onion-clean-cqrs-how-i-put-it-all-together/>
* Martin, Robert C. [_Clean Architecture: A Craftsman’s Guide to Software Structure and Design._](https://www.informit.com/store/clean-architecture-a-craftsmans-guide-to-software-structure-9780134494326) Pearson, 2017. Chapters 11 and 22.
* Meszaros, Gerard. _xUnit Test Patterns: Refactoring Test Code._ Addison-Wesley, 2007.
* North, Dan. "Introducing BDD." _Better Software_, March 2006. <https://dannorth.net/introducing-bdd/>
* Vernon, Vaughn. _Implementing Domain-Driven Design._ Addison-Wesley, 2013.

### Framework and Platform References

* Bauer, Christian, King, Gavin, and Gregory, Gary. _Java Persistence with Hibernate._ 2nd ed., Manning, 2015.
* _Hibernate ORM User Guide._ Red Hat. [Hibernate 7.4 · Fetching](https://github.com/hibernate/hibernate-orm/blob/7.4/documentation/src/main/asciidoc/userguide/chapters/fetching/Fetching.adoc) (cited for batch fetching and fetching strategies).
* _MySQL 8.4 Reference Manual._ Oracle. <https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html> (cited for InnoDB transaction isolation levels).
* _Spring Framework Reference Documentation — Data Access._ Spring. <https://docs.spring.io/spring-framework/reference/data-access/transaction.html> (cited for declarative transaction management).

### Standards and Specifications

* Nottingham, M. and Wilde, E. "Problem Details for HTTP APIs." RFC 7807, IETF, March 2016. <https://www.rfc-editor.org/rfc/rfc7807>
* Nottingham, M., Wilde, E. and Dalal, S. "Problem Details for HTTP APIs." RFC 9457, IETF, July 2023. <https://www.rfc-editor.org/rfc/rfc9457> (replaces RFC 7807; cited in [Stage 8](SELL-STOCK-08-ERRORS.md)).
* OpenAPI Initiative. _OpenAPI Specification, Version 3.0.3._ 2020. <https://spec.openapis.org/oas/v3.0.3>


## Acknowledgments

Thank you to [Víctor García](https://www.linkedin.com/in/garcia-victor/) for his collaboration on the hexagonal architecture diagram of the first editions of this tutorial.

See the broader [project acknowledgments](../../ACKNOWLEDGEMENTS.md).

---

[Learning path](SELL-STOCK-TUTORIAL.md) · [Comprehension exercises](../../extra-exercises/comprehension/SELL-STOCK-COMPREHENSION.md) · [Extra exercises](../../extra-exercises/EXTRA-EXERCISES.md)
