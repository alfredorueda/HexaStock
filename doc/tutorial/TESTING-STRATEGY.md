# Testing HexaStock: From One Rule to the Running Application

**Goal:** choose the smallest useful test for a question, then add evidence at the boundaries it cannot exercise.

**Prerequisites:** basic JUnit assertions and the [sale example](sellStocks/SELL-STOCK-01-BEHAVIOUR.md).

## Start with one question

Run the commands below from the repository root, or import `pom.xml` into your Java IDE and run the same Maven goals and options there. For individual tests you can also use your IDE’s JUnit runner.

If 12 shares are sold from lots of 10 at 100.00 and 5 at 120.00, is the cost basis 1240.00? A domain test can answer this without starting a database or web server:

```bash
./mvnw test -Dtest=HoldingTest
```

That test cannot tell us whether JSON fields are correct, the database mapper preserves lot order, or Spring selects the intended adapter. Those are different questions for other tests.

## A three-session learning path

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
<td><strong>1. Test rules and orchestration</strong></td>
<td>Domain, application and HTTP boundaries.</td>
<td>Checkpoint: tell a business assertion from an interaction assertion.</td>
<td><a href="testing/01-RULES-AND-ORCHESTRATION.md">01-RULES-AND-ORCHESTRATION.md</a></td>
</tr>
<tr>
<td><strong>2. Test adapters deterministically</strong></td>
<td>WireMock, Testcontainers and shared port contracts.</td>
<td>Checkpoint: say which external behavior is real and which is controlled.</td>
<td><a href="testing/02-ADAPTER-CONTRACTS.md">02-ADAPTER-CONTRACTS.md</a></td>
</tr>
<tr>
<td><strong>3. Verify the assembled system</strong></td>
<td>Integration, architecture and traceability.</td>
<td>Checkpoint: state what a passing check actually demonstrates.</td>
<td><a href="testing/03-INTEGRATION-AND-ARCHITECTURE.md">03-INTEGRATION-AND-ARCHITECTURE.md</a></td>
</tr>
</tbody>
</table>

Allow about 10 minutes per session, plus time to run the examples. The sessions refer to existing test classes instead of maintaining duplicate copies of their entire setup.

## The test map

| Boundary | Typical tools | Main evidence | Fast group? |
|---|---|---|---|
| Domain | JUnit | Arithmetic, state changes and invalid operations. | Yes |
| Application | JUnit, Mockito | Coordination of domain objects and ports. | Yes |
| Inbound REST | `@WebMvcTest`, MockMvc | Input conversion, response JSON and error translation. | No |
| Market-data adapters | WireMock | Requests and parsing against controlled HTTP responses. | Yes |
| Persistence adapters | Mapper tests, Testcontainers | Representation round trips and selected database behavior. | Mappers yes, database tests no |
| Assembled application | `@SpringBootTest`, RestAssured | Wiring and complete request flows in a configured environment. | No |
| Architecture | ArchUnit | Rules 1–14: layers inside each feature, borders between features, no class outside a known layer, only the portfolio domain and its persistence adapters may use the listed reconstruction operations, every portfolio use case takes the user first. | Yes |

Test classes live in the same feature package as the code they test. For example, `PortfolioTest` is in `src/test/java/.../portfolio/domain/`.

These scopes overlap deliberately. An integration test may detect an arithmetic error too; a domain test usually makes that error easier to isolate. No layer has exclusive ownership of every defect category.

## Run a focused test or the complete build

Use JDK 25. HexaStock is one Maven module, so there is no `install` step and no `-pl`. Run every command from the repository root:

| Command | What runs | Docker? |
|---|---|---|
| `./mvnw test -Dgroups=fast` | Tests tagged `@Tag("fast")`: domain, services with Mockito, mappers, market-data adapters with WireMock, the retry aspect and the architecture rules (366 at the revision shown below). | No |
| `./mvnw test -Dgroups=architecture` | Only the ArchUnit rules (a few seconds). | No |
| `./mvnw test -Dtest=HoldingTest` | Just the holding domain tests. | No |
| `./mvnw verify` | The standard Maven suite, including web slices, Testcontainers and REST integration tests, plus the JaCoCo report. | Yes |

The chart is a historical snapshot. To reproduce the totals, use [the revision before the cost-basis regression test](https://github.com/alfredorueda/HexaStock/commit/dbcbfeddbbb2f1c792cd48efb12912dcb6c88c7c). Adding one domain test and three retry policy tests brought the fast count to 370. Two more rollback scenarios need Docker, bringing the standard suite to 535 at that point. Counts will change as tests are added.

![Tests per boundary, as counted by Surefire: 366 of 529 are in the fast group](../../.gitbook/assets/testing-test-counts.png)

[Open the full-size chart (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/testing/diagrams/Rendered/testing-test-counts.svg)

Tag a new fast test class with `@Tag("fast")` so the fast run picks it up. Leave that tag off tests that need Docker. The standard build includes both groups.

**Working on a lab?** The names `Lab1Checks`, `Lab2Checks` and `Lab3Checks` fall outside the default name patterns in this project's `pom.xml`. Run [your lab check](../labs/LABS.md#public-checks) separately, even when `verify` is green.

For database-backed tests, start Docker. Testcontainers creates the databases; you do not need `docker compose`.

CI runs `test -Dgroups=architecture`, `test -Dgroups=fast` and `clean verify`, in this order. Then it runs the starting checks of the labs and one sale in Chrome ([CI configuration](../../CI_SETUP.md)).

Surefire runs names matching `*Test` and `*Tests`, including `*IntegrationTest`. There is no Failsafe configuration. The Maven phase name alone does not describe a test's infrastructure needs. The `fast` tag does: a fast test needs no Docker, no Spring Boot application and no API key. (`StockPriceCacheTest` starts only a tiny Spring context to check the quote cache.)

Test results are in `target/surefire-reports/`. The JaCoCo report is in `target/site/jacoco/` after `./mvnw verify`. Test totals change as tests are added, so read current counts from the reports. Test-method counts, parameterized invocations and nested classes are different measures.

Start with [session 1: test rules and orchestration](testing/01-RULES-AND-ORCHESTRATION.md).

## References

### Foundational Works

- Beck, Kent. *Test-Driven Development: By Example.* Addison-Wesley, 2003.
- Cockburn, Alistair. \"Hexagonal Architecture.\" 2005. <https://alistair.cockburn.us/hexagonal-architecture/>
- Cohn, Mike. *Succeeding with Agile: Software Development Using Scrum.* Addison-Wesley, 2009. (The test pyramid.)
- Evans, Eric. *Domain-Driven Design: Tackling Complexity in the Heart of Software.* Addison-Wesley, 2003.
- Fowler, Martin. \"TestPyramid.\" *martinfowler.com*, 2012. <https://martinfowler.com/bliki/TestPyramid.html>
- Fowler, Martin. \"TestDouble.\" *martinfowler.com*, 2006. <https://martinfowler.com/bliki/TestDouble.html>
- Meszaros, Gerard. *xUnit Test Patterns: Refactoring Test Code.* Addison-Wesley, 2007.
- North, Dan. "Introducing BDD." *Better Software*, March 2006. <https://dannorth.net/blog/introducing-bdd/>
- Vernon, Vaughn. *Implementing Domain-Driven Design.* Addison-Wesley, 2013.

### Testing Framework Documentation

- **JUnit 6 (Jupiter API, same annotations as JUnit 5):** <https://docs.junit.org/current/user-guide/>
- **Mockito:** <https://site.mockito.org/>
- **AssertJ:** <https://assertj.github.io/doc/>
- **Testcontainers:** <https://testcontainers.com/>
- **WireMock:** <https://wiremock.org/docs/>
- **ArchUnit:** <https://www.archunit.org/userguide/html/000_Index.html>
- **REST Assured:** <https://rest-assured.io/>

### Spring Testing Documentation

- **`@WebMvcTest`:** <https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html#testing.spring-boot-applications.spring-mvc-tests>
- **`@DataJpaTest`:** <https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html#testing.spring-boot-applications.autoconfigured-spring-data-jpa>
- **`@SpringBootTest`:** <https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html>

### Project Documents

- [Sell Stock Tutorial](sellStocks/SELL-STOCK-TUTORIAL.md) — end-to-end use case traced through every code layer
- [Tutorial README — Traceability Chain](README.md) — `@SpecificationRef` architecture and identifier conventions
- [Stock Portfolio API Specification](../stock-portfolio-api-specification.md) — every use case with its acceptance criteria
- [Gherkin Feature Files](https://github.com/alfredorueda/HexaStock/tree/main/doc/features) — one `.feature` file per use case, describing its behavior; they are not executed, and JUnit tests point to their scenario IDs with `@SpecificationRef`
- [Concurrency Control: Pessimistic Locking and Optimistic Concurrency](CONCURRENCY-PESSIMISTIC-LOCKING.md) — race-condition demonstrations with real tests
- [Architecture map](../architecture/ARCHITECTURE-MAP.md) — the feature packages and the architecture rules the ArchUnit tests check

---

*This document is part of the [HexaStock documentation ecosystem](sellStocks/SELL-STOCK-REFERENCE.md).*
