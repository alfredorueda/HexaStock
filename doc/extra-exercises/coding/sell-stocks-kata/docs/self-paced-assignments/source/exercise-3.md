---
title: "Exercise 3 — Plug in the web and the database"
subtitle: "Spring Boot 4, a REST adapter and a JPA adapter around the same hexagon"
footer: "Sell Stocks Kata — Exercise 3"
lang: en
---

**Goal:** plug a REST adapter and a JPA adapter into the ports of Exercise 2 and let Spring Boot wire them, without changing the application service or a single business rule.

- **You start from:** your repository at tag `ex2`: the hexagon in plain Java, about 75 green tests and eight architecture rules.
- **You finish with:** Spring Boot 4.2.1, a REST API with five endpoints, a JPA adapter on H2, a composition root, one port contract that two adapters pass, 13 architecture rules, and the tag `ex3`.
- **Time:** a first session (2 h) for Steps 1 and 2, and about 5 h more for Steps 3 to 7. This is the longest exercise: start Step 3 early.

## What this exercise adds

The application ring does not change at all. You add two adapters, one class that wires them, and one small door in the domain.

![The REST adapter calls the inbound ports. The JPA adapter implements PortfolioPort. SpringAppConfig creates the service and plugs the adapters in. Solid arrow: a call at run time; hollow head: implements; plain dashed arrow: creates.](images/ex3-adapters.png){width=84%}

## Why adapters

An adapter **translates**. It has no business rules.

- The REST adapter turns JSON into value objects, calls one use case, and turns the answer or the exception back into HTTP.
- The JPA adapter turns a `Portfolio` into rows, and rows back into a `Portfolio`.

If you write an `if` about shares or cash in an adapter, it is in the wrong place. That rule already lives in `Portfolio`.

**The controller sees only use cases.** Its constructor takes the five inbound-port interfaces. It knows neither `PortfolioService` nor the database, so five stubs are enough to test it.

**The domain stays free of JPA.** In the Internet Applications Laboratory course (IAL in English, LAI in Catalan) you put `@Entity` on your domain classes. That is quick, but then the table shapes the class: Hibernate wants a no-argument constructor and fields it can write. Here the JPA adapter has its own classes, one per table, and a mapper copies data between the two models. You write more classes. In return, `Portfolio` keeps its private constructors and its rules.

![Two models: the domain keeps the rules, the JPA entities keep the table shape, and the mapper sits in the adapter. No arrow leaves the domain: it does not know the entities.](images/ex3-two-models.png){width=100%}

**Spring wires the core; it does not shape it.** `PortfolioService` gets no `@Service`. A `@Bean` method in a `bootstrap` package creates it with the same constructor your Exercise 2 test calls. That class is the **composition root**: the one place that knows which adapter goes behind which port. Adapters may use Spring annotations such as `@Component`: they are the framework's side of the hexagon.

## Steps

### Step 1 — Switch to Spring Boot 4.2.1

Make `spring-boot-starter-parent` the parent of your `pom.xml`. It manages the versions of Spring, Hibernate, H2, JUnit, AssertJ and Mockito. Delete your `<dependencyManagement>` block (the `junit-bom` import), and replace your `<properties>`, `<dependencies>` and `<plugins>` with the blocks below. JUnit, AssertJ and Mockito now come with `spring-boot-starter-test`.

Spring Boot 4 renamed the web starter (`-web` was the Boot 3 name), gave each test slice its own starter, and moved the test annotations:

| You write | Import it from | It comes with |
|---------------------------------|-------------------------------------------|------------------------|
| `@WebMvcTest` | <code>org.springframework.boot.<wbr>webmvc.test.autoconfigure</code> | `spring-boot-starter-webmvc-test` |
| `@DataJpaTest` | <code>org.springframework.boot.<wbr>data.jpa.test.autoconfigure</code> | `spring-boot-starter-data-jpa-test` |
| `@MockitoBean` (`@MockBean` is gone) | <code>org.springframework.test.<wbr>context.bean.override.mockito</code> | `spring-boot-starter-test` |
| `RestTestClient` | <code>org.springframework.test.<wbr>web.servlet.client</code> | `spring-boot-starter-test` |
| `@AutoConfigureRestTestClient` | <code>org.springframework.boot.<wbr>resttestclient.autoconfigure</code> | `spring-boot-starter-webmvc-test` |

`TestRestTemplate` is deprecated for removal since Boot 4.2: use `RestTestClient`.

```{.long label="pom.xml: the parent, the properties and the dependencies"}
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.1</version>
    <relativePath/>
</parent>

<properties>
    <java.version>25</java.version>
    <archunit.version>1.5.1</archunit.version>
</properties>

<dependencies>
    <!-- Inbound adapter: Spring MVC, embedded Tomcat, JSON -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webmvc</artifactId>
    </dependency>
    <!-- Outbound adapter: JPA, Hibernate, Spring Data -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>com.h2database</groupId>
        <artifactId>h2</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <!-- Spring Boot 4 ships each test slice in its own starter -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webmvc-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>com.tngtech.archunit</groupId>
        <artifactId>archunit-junit5</artifactId>
        <version>${archunit.version}</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

```{.long label="pom.xml: the plugins"}
<plugins>
    <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
    </plugin>
    <!-- Mockito as a -javaagent, as in HexaStock: no warnings on JDK 25 -->
    <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-dependency-plugin</artifactId>
        <executions>
            <execution><goals><goal>properties</goal></goals></execution>
        </executions>
    </plugin>
    <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-surefire-plugin</artifactId>
        <configuration>
            <argLine>"-javaagent:${org.mockito:mockito-core:jar}"</argLine>
        </configuration>
    </plugin>
</plugins>
```

Add `SellStocksApplication`, annotated with `@SpringBootApplication`, to the root package `cat.tecnocampus.sellstocks`. Then add the settings:

```{label="src/main/resources/application.properties"}
spring.application.name=sell-stocks
spring.datasource.url=jdbc:h2:mem:sellstocks;DB_CLOSE_DELAY=-1
spring.jpa.hibernate.ddl-auto=create-drop
# The controller never sees an entity, so it never needs a lazy load
spring.jpa.open-in-view=false
# Spring's own errors (broken JSON, wrong method) are Problem Details too
spring.mvc.problemdetails.enabled=true
# 1.5 shares is a 400, not 1 share
spring.jackson.deserialization.accept-float-as-int=false
# A missing JSON field is a 400, not a NullPointerException
spring.jackson.deserialization.fail-on-null-creator-properties=true
```

::: note
**H2 and a generated schema are simplifications.** H2 runs in memory, and Hibernate creates the tables from your entities at start-up. HexaStock uses MySQL, and its tests start a real MySQL with Testcontainers ([ADR-009](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-009-testcontainers-for-integration-tests.md)).
:::

Run `./mvnw -B -ntp verify`. All Exercise 2 tests stay green: no test starts Spring yet.

### Step 2 — The REST adapter, test first

The API has five endpoints. Each one calls exactly one use case.

| Method and path | Body | Success |
|------------------------------------|------------------------------|----------------------------|
| `POST /api/portfolios` | `{"ownerName": "Alice"}` | `201 Created`, a `Location` header and the portfolio |
| `GET /api/portfolios/{id}` | | `200 OK`, the portfolio with its holdings and lots |
| `POST /api/portfolios/{id}/deposits` | `{"amount": 1600.00}` | `200 OK`, empty body |
| `POST /api/portfolios/{id}/purchases` | `{"ticker": "AAPL", "quantity": 10}` | `200 OK`, empty body |
| `POST /api/portfolios/{id}/sales` | `{"ticker": "AAPL", "quantity": 12}` | `200 OK`, proceeds, cost basis and profit |

The table below is the error contract. Every error in it answers with a Problem Details body (RFC 9457), of type `application/problem+json`, and the exception message becomes the `detail`, word for word. Any other exception is still a `500` with Spring Boot's default error body (see the `GOOG` question at the end).

| Exception | Status | Title in the body |
|------------------------------|------|----------------------|
| `InvalidQuantityException`, `InvalidAmountException`, `InvalidTickerException` | 400 | `Invalid Quantity`, `Invalid Amount`, `Invalid Ticker` |
| `PortfolioNotFoundException`, `HoldingNotFoundException` | 404 | `Portfolio Not Found`, `Holding Not Found` |
| `ConflictQuantityException`, `InsufficientFundsException` | 409 | `Conflict Quantity`, `Insufficient Funds` |
| a missing field or broken JSON | 400 | `Bad Request` (Spring's own Problem Details) |

For example, selling 16 of Alice's 15 shares answers `409` with this body:

```{label="The body of a 409"}
{
  "detail": "Not enough shares to sell. Available: 15, Requested: 16",
  "status": 409,
  "title": "Conflict Quantity"
}
```

Write these classes in `portfolio.adapter.in.web`:

- `PortfolioRestController`: `@RestController` and `@RequestMapping("/api/portfolios")`. Its constructor takes the five use cases.
- The request and response records below: copy them, one public record per file. Give each response a static `from(...)` that builds it from the domain object. Never send a domain object as JSON: renaming a field in `Portfolio` would silently change your API. If the domain does not have the getters you need yet, such as `getHoldings()` and `getTicker()`, add them.
- `PortfolioExceptionHandler`: a `@RestControllerAdvice` with one `@ExceptionHandler` per exception.

```{.long label="adapter/in/web: the request and response records"}
record CreatePortfolioRequest(String ownerName) {}
record DepositRequest(BigDecimal amount) {}
record PurchaseRequest(String ticker, int quantity) {}
record SaleRequest(String ticker, int quantity) {}

record SaleResponse(String portfolioId, String ticker, int quantity,
        BigDecimal proceeds, BigDecimal costBasis, BigDecimal profit) {}

record PortfolioResponse(String id, String ownerName, BigDecimal balance,
        List<HoldingResponse> holdings) {
    record HoldingResponse(String ticker, int totalShares,
            List<LotResponse> lots) {}
    record LotResponse(int initialShares, int remainingShares,
            BigDecimal unitPrice, LocalDateTime purchasedAt) {}
}
```

```{label="PortfolioExceptionHandler: one handler and the helper"}
@ExceptionHandler(ConflictQuantityException.class)
ProblemDetail conflictQuantity(ConflictQuantityException e) {
    return problem(HttpStatus.CONFLICT, "Conflict Quantity", e);
}

private static ProblemDetail problem(HttpStatus status, String title,
                                     RuntimeException e) {
    ProblemDetail problem =
            ProblemDetail.forStatusAndDetail(status, e.getMessage());
    problem.setTitle(title);
    return problem;
}
```

Start with the test. `@WebMvcTest` starts only the web layer: controller, advice and JSON. No configuration class, no database, so each use case is a `@MockitoBean`.

```{.long label="PortfolioRestControllerTest: the set-up and the sale"}
@WebMvcTest(PortfolioRestController.class)
class PortfolioRestControllerTest {

    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final PortfolioId P1 = PortfolioId.of("p-1");

    @Autowired private MockMvc mockMvc;

    @MockitoBean private CreatePortfolioUseCase createPortfolio;
    @MockitoBean private GetPortfolioUseCase getPortfolio;
    @MockitoBean private DepositUseCase deposit;
    @MockitoBean private BuyStockUseCase buyStock;
    @MockitoBean private SellStockUseCase sellStock;

    @Test
    void sellStock() throws Exception {
        when(sellStock.sellStock(P1, AAPL, ShareQuantity.of(12)))
            .thenReturn(new SellResult(Money.of("1800.00"),
                    Money.of("1240.00"), Money.of("560.00")));

        mockMvc.perform(post("/api/portfolios/{id}/sales", "p-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"ticker": "AAPL", "quantity": 12}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.proceeds").value(1800.00))
            .andExpect(jsonPath("$.costBasis").value(1240.00))
            .andExpect(jsonPath("$.profit").value(560.00));
    }
}
```

Then add these tests, about 15 runs in all:

- **Create:** `201`, the `Location` header and an empty portfolio. **Read:** the lots come oldest first.
- **Deposit and purchase:** `verify` that the use case received value objects, such as `Money.of("1600.00")`.
- **The error contract:** one `@ParameterizedTest` with a `@MethodSource` that gives each exception, its status and its title. The stub throws the exception; the test checks `status`, `title`, `detail` and the content type.
- **Bad input:** a ticker `"aapl"` answers `400`, and `verifyNoInteractions(sellStock)` passes. A body `{}` sent to `/deposits` answers `400`; without the last line of `application.properties` it would be a `NullPointerException` and a `500`. A quantity of `1.5` and broken JSON also answer `400`.

### Step 3 — The JPA adapter

Write six classes in `portfolio.adapter.out.jpa`:

| Class | Its job |
|-------------------------------|------------------------------------------------|
| `PortfolioJpaEntity`, `HoldingJpaEntity`, `LotJpaEntity` | The table shape: `@Entity` on the tables `portfolio`, `holding` and `lot`. Data and getters, a `protected` no-argument constructor for Hibernate, no rules. |
| `PortfolioJpaMapper` | `final`, package-private, two static methods: `toJpaEntity(Portfolio)` and `toDomain(PortfolioJpaEntity)`. |
| `PortfolioSpringDataRepository` | Package-private: `interface ... extends JpaRepository<PortfolioJpaEntity, String>`. |
| `JpaPortfolioRepository` | `@Component` and Spring's `@Transactional` (`org.springframework.transaction.annotation`); `implements PortfolioPort` with the two classes above. |

**One small door in the domain.** The mapper must rebuild an existing portfolio with its id, its creation time and its lots. `Portfolio.create` would make a new id, and your constructors are private. Add three factories:

```{label="The three factories in the domain"}
// Portfolio
public static Portfolio reconstitute(PortfolioId id, String owner,
        Money balance, LocalDateTime createdAt, List<Holding> holdings)
// Holding: the lots come oldest first
public static Holding reconstitute(HoldingId id, Ticker ticker,
        List<Lot> lotsOldestFirst)
// Lot
public static Lot reconstitute(LotId id, ShareQuantity initialShares,
        ShareQuantity remainingShares, Price unitPrice,
        LocalDateTime purchasedAt)
```

`reconstitute` checks only that the object is whole: one holding per ticker, never more shares left than bought. It skips the business rules, so only outbound adapters may call it (Rule 12).

The mapper also reads the state it copies. Add the getters you do not have yet, for example `getId()` on `Holding` and `Lot`, `getOwner()`, `getCreatedAt()` and `getPurchasedAt()`.

**FIFO lives in the order of a list.** The lots must come back from the database in the order they were bought:

```{label="HoldingJpaEntity: the lots"}
@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
@JoinColumn(name = "holding_id", nullable = false)
@OrderColumn(name = "lot_order")
private List<LotJpaEntity> lots = new ArrayList<>();
```

`@OrderColumn` stores each lot's position, so the order survives even when two lots have the same time. `orphanRemoval` deletes the row of a lot that left the list. `PortfolioJpaEntity` maps its holdings the same way.

Three mistakes are common:

- **No `@Transactional` on the adapter.** The mapper reads the lazy `holdings` list after `findById` has closed the database session: `LazyInitializationException`.
- **`@GeneratedValue` on the ids.** The domain already set them, so Hibernate fails with a misleading "Row was already updated or deleted by another transaction". Write only `@Id private String id;`.
- **No `orphanRemoval`.** Without it on the holdings, a sold-out holding comes back, and `soldOutHoldingIsRemoved` is red. Without it on the lots, the row of an emptied lot stays: the port contract cannot see it, but selling the last share later fails with a foreign key error. The optional row-count test in Step 4 finds it.

For now, each call to the adapter is one short transaction: loading is one, saving is another. Exercise 4 shows what can happen between the two.

### Step 4 — One contract, two adapters

A port is a promise. Write it once, as an abstract test, and run it against every adapter. Put `AbstractPortfolioPortContractTest` in `src/test`, in the package of the port. It has no Spring; each subclass gives it the adapter through `protected abstract PortfolioPort port();`.

| Contract test | It checks |
|-----------------------------|------------------------------------------------|
| `savedPortfolioIsFound` | same id, owner, balance and creation time |
| `unknownIdGivesEmpty` | an empty `Optional` |
| `holdingsAndLotsSurviveARoundTrip` | Alice's baseline: cash 0.00, lots 10 @ 100.00 then 5 @ 120.00 |
| `savingAgainUpdates` | after selling 12 and saving: cash 1800.00, one lot, 3 of 5 @ 120.00 |
| `soldOutHoldingIsRemoved` | after selling all 15: no holding |
| `unsavedChangeIsNotStored` | a sale that is never saved leaves cash 0.00 and both lots |
| `lotsWithTheSameTimeKeepTheirOrder` | two lots with the same time come back in FIFO order |

When a test compares the creation time, build the portfolio with `Portfolio.reconstitute` and a fixed time, for example `LocalDateTime.of(2026, 2, 2, 9, 30)`. `now()` can carry nanoseconds that the database does not keep, so the test would pass on one computer and fail on another. For `lotsWithTheSameTimeKeepTheirOrder`, give two `Lot.reconstitute` calls the same `purchasedAt`.

Put each subclass in its adapter's test package, `portfolio/adapter/out/memory` and `portfolio/adapter/out/jpa`:

```{.long label="The two subclasses"}
class InMemoryPortfolioRepositoryContractTest
        extends AbstractPortfolioPortContractTest {
    private final InMemoryPortfolioRepository repository =
            new InMemoryPortfolioRepository();
    @Override protected PortfolioPort port() { return repository; }
}

@DataJpaTest
@Import(JpaPortfolioRepository.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class JpaPortfolioRepositoryContractTest
        extends AbstractPortfolioPortContractTest {
    @Autowired private JpaPortfolioRepository repository;
    @Override protected PortfolioPort port() { return repository; }
}
```

`@DataJpaTest` normally wraps each test in one transaction that is rolled back. `NOT_SUPPORTED` switches that off: every save commits and every load reads the tables, as in the running application.

**Expect red, and not where you think.** The in-memory adapter fails `unsavedChangeIsNotStored`: cash 1800.00 where 0.00 was expected. It hands back the very object it stored, so a change leaks in without a save: the trap of Exercise 2, now caught by a contract. Fix it: store a copy and return a copy, built with `reconstitute`, as a database does. Delete the Exercise 2 `InMemoryPortfolioRepositoryTest`; the contract replaces it.

Add `JpaPortfolioRepositoryTest`, with the same three annotations as the JPA contract test, for what only the JPA adapter can get wrong:

- The JPA metamodel lists exactly `PortfolioJpaEntity`, `HoldingJpaEntity` and `LotJpaEntity`: autowire the `EntityManagerFactory` and read `getMetamodel().getEntities()`. The domain classes are not entities.
- *Optional:* Alice sells 12, then the last 3. Count rows with an autowired `JdbcClient`: the emptied lots and the sold-out holding have no rows left, and the portfolio row is still there.

### Step 5 — Wire it and run it

Now plug both adapters in. Write `SpringAppConfig` in `cat.tecnocampus.sellstocks.bootstrap`:

```{label="bootstrap/SpringAppConfig.java"}
@Configuration
public class SpringAppConfig {

    @Bean
    PortfolioService portfolioService(PortfolioPort portfolioPort,
            StockPriceProviderPort stockPriceProviderPort) {
        return new PortfolioService(portfolioPort, stockPriceProviderPort);
    }

    // Add a second @Bean: a FixedStockPriceAdapter with
    // AAPL at 150.00 and MSFT at 300.00
}
```

Spring fills `portfolioPort` with the JPA adapter, found through `@Component`. The in-memory adapter has no annotation, so Spring never sees it. The controller asks for five use cases, and Spring gives it this one bean five times.

Start the application with `./mvnw spring-boot:run` and try it. On Windows, run these commands in Git Bash, which is installed with Git.

```{label="A short session with curl"}
curl -i -X POST localhost:8080/api/portfolios \
     -H 'Content-Type: application/json' -d '{"ownerName":"Alice"}'
# 201, Location: /api/portfolios/<id>
curl -X POST localhost:8080/api/portfolios/<id>/deposits \
     -H 'Content-Type: application/json' -d '{"amount":3000.00}'
curl -X POST localhost:8080/api/portfolios/<id>/purchases \
     -H 'Content-Type: application/json' -d '{"ticker":"AAPL","quantity":10}'
curl localhost:8080/api/portfolios/<id>
```

Then let a test do the same, with the whole application on a random port:

```{.long label="SellStocksEndToEndTest: the set-up"}
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class SellStocksEndToEndTest {

    @Autowired private RestTestClient client;
    @Autowired private FixedStockPriceAdapter prices;  // the test sets prices

    private RestTestClient.ResponseSpec post(String uri, String json) {
        return client.post().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(json)
                .exchange();
    }
}
```

Write three tests. Build Alice's baseline over HTTP; she sells 12 at 150.00 and gets 1800.00, 1240.00 and 560.00, and a `GET` shows cash 1800.00 and one lot, 3 @ 120.00. Selling 16 answers `409` and changes nothing. An unknown id answers `404`.

![The new tests. The contract and web tests make one part real; the end-to-end test runs the whole application.](images/ex3-tests.png){width=82%}

### Step 6 — Extend the rules

Spring and Hibernate are now on the classpath, so a wrong import compiles. Keep Rules 1 to 8 as they are, and add five:

| # | Rule | What it forbids |
|----|---------------------------------------|------------------------------------------|
| 9 | Inbound adapters only call inbound ports | a controller using `port.out`, the service or an outbound adapter |
| 10 | Adapters do not depend on each other | the JPA adapter using the in-memory one, the web adapter using JPA |
| 11 | JPA entities live only in the JPA adapter | `@Entity` on a domain class, as in IAL |
| 12 | Only outbound adapters call `reconstitute` | a controller building a portfolio with any balance it likes |
| 13 | Nothing depends on `bootstrap` | an adapter reading `SpringAppConfig` |

```{label="HexagonalArchitectureTest: new constants and Rule 9"}
private static final String PORT_OUT = ROOT + "..application.port.out..";
private static final String SERVICE = ROOT + "..application.service..";
private static final String ADAPTER_IN = ROOT + "..adapter.in..";
private static final String ADAPTER_OUT = ROOT + "..adapter.out..";

@ArchTest
static final ArchRule rule9_controllersOnlyCallInboundPorts =
        noClasses().that().resideInAPackage(ADAPTER_IN)
            .should().dependOnClassesThat()
            .resideInAnyPackage(PORT_OUT, SERVICE, ADAPTER_OUT)
            .as("Rule 9: inbound adapters only call inbound ports");
```

Useful pieces for the others: `slices().matching(ROOT + ".portfolio.adapter.(*).(*)..").should().notDependOnEachOther()` for Rule 10, `areAnnotatedWith(Entity.class)` for Rule 11, `callMethodWhere(target(name("reconstitute")))` for Rule 12 (static imports from `JavaCall.Predicates` and `HasName.Predicates`), and `resideOutsideOfPackage(...)` for Rule 13.

**Prove every new rule:** add a class that breaks it, run `./mvnw verify`, read the red message, delete the class. Then put `@Service` on `PortfolioService` and watch Rule 4 fail.

```{label="Classes that break a rule (add, watch it fail, delete)"}
// Rules 1 and 11, in domain/
@Entity public class PortfolioRow { @Id String id; }

// Rule 9, in adapter/in/web/
public class ShortcutController { PortfolioPort port; }

// Rule 13, in adapter/out/price/
public class PriceReader { SpringAppConfig config; }
```

### Step 7 — Compare, write the README, tag

Read [Trace a sale through both versions](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) first: it follows Alice's sale through HexaStock and its layered twin. Then open the branch [`teaching/lai-to-dsi-layered`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/TEACHING-BRANCH.md). It is the same application, written in the layered style of IAL. Find three things:

1. In [`Portfolio`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java): the `@Entity` annotation and the `protected Portfolio()` constructor that Hibernate needs.
2. In [`PortfolioStockOperationsService`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/PortfolioStockOperationsService.java): `@Service`, and a Spring Data repository used directly, with no port.
3. In [`PortfolioController`](https://github.com/alfredorueda/HexaStock/blob/teaching/lai-to-dsi-layered/src/main/java/io/github/alfredorueda/hexastock/portfolio/web/PortfolioController.java): which class it calls.

Write one row of the README table below for each difference you found, at least three.

Add these sections to your `README.md`:

```{.long label="README.md: Exercise 3 sections"}
## Exercise 3: the API
| Method and path                | Use case         | Success |
|--------------------------------|------------------|---------|
| POST /api/portfolios/{id}/sales | SellStockUseCase | 200     |
| ...                            | ...              | ...     |

## Exercise 3: tests
| Test class                         | Kind         | What it checks   | Runs |
|------------------------------------|--------------|------------------|------|
| JpaPortfolioRepositoryContractTest | @DataJpaTest | the port contract | 7   |
| ...                                | ...          | ...              | ...  |

## Architecture rules checked by the build
| Rule | Forbids | How I proved it fails |
|------|---------|-----------------------|
| ...  | ...     | ...                   |

## Layered or hexagonal?
| In the layered branch | In my solution | What the difference costs or buys |
|-----------------------|----------------|-----------------------------------|
| ... (at least three rows)                                                 |
```

```{label="Hand in"}
./mvnw -B -ntp verify
git add .
git commit -m "Exercise 3: plug in the web and the database"
git tag ex3
git push origin main --tags
```

## The rules the build checks

| What must stay true | Checked by |
|-------------------------------------------|---------------------------------------|
| The domain knows no framework, and no domain class is an entity | ArchUnit Rules 1 and 11 |
| The service has no Spring annotation | ArchUnit Rule 4 |
| Nothing depends on the composition root (`bootstrap`) | ArchUnit Rule 13 |
| Controllers call only use cases; adapters do not know each other | ArchUnit Rules 9 and 10 |
| Only outbound adapters rebuild an aggregate | ArchUnit Rule 12 |
| Both adapters keep the promise of `PortfolioPort` | the contract test, run twice |
| Only the `*JpaEntity` classes are mapped | `JpaPortfolioRepositoryTest` |
| Every exception has its status, title and detail | `PortfolioRestControllerTest` |
| A sale works over HTTP and H2; a rejected one changes nothing | `SellStocksEndToEndTest` |

## Check yourself

::: checks
| # | Check | Required result | Yours |
|--|-----------|-------------------|-----|
| 1 | `./mvnw -B -ntp verify` on a fresh clone | `BUILD SUCCESS`, around 113 test runs, none failing | |
| 2 | `git diff ex2` on the `application` package of `src/main` | no change at all | |
| 3 | `git diff ex2` on the `domain` package | only the three `reconstitute` factories, the getters the mapper reads and, if your constructors created the id or the time, those non-public constructors | |
| 4 | Annotations on the classes of `application` | none, not even `@Service` | |
| 5 | The constructor of `PortfolioRestController` | five `...UseCase` parameters, nothing else | |
| 6 | Sell 12 AAPL at 150.00 over HTTP, then `GET` | 1800.00, 1240.00, 560.00; cash 1800.00; one lot, 3 @ 120.00 | |
| 7 | Sell 16 AAPL over HTTP | `409`, `application/problem+json`, title `Conflict Quantity`; nothing changed | |
| 8 | In `SpringAppConfig`, add a `@Primary` `@Bean` that returns a new in-memory adapter | the whole build stays green, and only `SpringAppConfig` changed; remove the bean again | |
| 9 | Remove `@Transactional` from `JpaPortfolioRepository` | `LazyInitializationException` in the JPA tests | |
| 10 | The contract test in the report | 7 runs for each adapter, all green | |
| 11 | Put `@Service` on `PortfolioService` | Rule 4 fails and names `PortfolioService` | |
| 12 | `HexagonalArchitectureTest` in the report | 13 runs, one per rule | |
:::

## What to hand in

- Your repository, with the tag `ex3` on the commit you hand in.
- `./mvnw -B -ntp verify` green on that commit.
- A `README.md` with the earlier sections, plus the API table, the table of tests, the 13 architecture rules with how you proved each one fails, and your comparison with the layered branch.

## Talk about it in class

::: question
You wrote three entity classes and a mapper that the layered branch does not need. Name one change to the business that is easier with your design, and one change that is easier with the layered one.
:::

::: question
`reconstitute` skips the business rules. Is that a hole in the aggregate? What would go wrong if a controller could call it?
:::

::: question
Selling a ticker that has no price, for example `GOOG`, answers `500`. Which status should it be? Which class should decide: the domain, the service, the price adapter or the exception handler?
:::

::: question
Today loading and saving are two separate transactions. Imagine two sales of 10 AAPL for Alice, one second apart, and then at the same moment. What can go wrong in the second case? Keep your answer for Exercise 4.
:::

## Where this is in HexaStock

::: note
HexaStock has the same two adapters inside its `portfolio` feature. Its [`PortfolioRestController`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioRestController.java) calls use cases, and its JPA adapter keeps entities and mappers in [`adapter/out/persistence/jpa`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/out/persistence/jpa/repository/JpaPortfolioRepository.java). A second adapter for MongoDB implements the same port, and the same [`AbstractPortfolioPortContractTest`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/AbstractPortfolioPortContractTest.java) runs against both. [`SpringAppConfig`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java) creates every service. Some differences are on purpose:

- HexaStock rebuilds the aggregate with a constructor and `Holding.addLotFromPersistence`; you use `reconstitute`, and Rule 12 guards it.
- HexaStock uses `@OrderBy` with purchase time and a stored position for ties. Your `@OrderColumn` keeps the list order directly. Both preserve the order of purchases with equal times.
- HexaStock's JPA adapter has no `@Transactional`, because its services are transactional; yours needs it until Exercise 4.
- Your Rules 9, 10, 12 and 13 are close to its Rules 5, 6b, 13 and 7.

Read next:

- [Stage 4 of the sell tutorial: cross the HTTP boundary](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md), [Stage 6: save and reload the aggregate](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md) and [Stage 8: trace failures](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-08-ERRORS.md)
- [Testing: adapter contracts](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/testing/02-ADAPTER-CONTRACTS.md) and [the assembled system](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md)
- [From IAL to ISD](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/LAI-TO-DSI.md) (ISD: Information Systems Design)
- [ADR-005: REST errors as Problem Details](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-005-rest-api-with-rfc7807-errors.md), [ADR-008: JPA with a separate persistence model](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-008-mysql-jpa-with-domain-persistence-mapping.md) and [ADR-015: wiring in a configuration class](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-015-explicit-bean-wiring-via-configuration.md)
:::

## What's next

[Exercise 4](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-4-self-paced-assignment.pdf) starts two sales of the same portfolio at the same time, watches one of them get lost, and fixes it: one transaction per use case, and a lock on the aggregate while it changes.
