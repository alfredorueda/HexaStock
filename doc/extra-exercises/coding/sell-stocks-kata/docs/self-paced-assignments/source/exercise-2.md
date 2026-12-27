---
title: "Exercise 2 — Put a hexagon around it"
subtitle: "Use-case interfaces, an application service that owns its ports, and two in-memory adapters, still in plain Java"
footer: "Sell Stocks Kata — Exercise 2"
lang: en
---

**Goal:** wrap your Exercise 1 domain in a hexagon: use cases as inbound ports, one application service, two outbound ports and two in-memory adapters, with rules that the build checks. Still no framework.

- **You start from:** your repository at tag `ex1`: the `Portfolio` aggregate, about 50 green tests and two ArchUnit rules.
- **You finish with:** five inbound ports, two outbound ports, `PortfolioService`, two outbound adapters, tests that run every use case through the adapters, eight architecture rules, and the tag `ex2`.
- **Time:** a first session (2 h) for Steps 1 to 5, and about 2 h more for Steps 6 and 7.

## What this exercise adds

The domain does not change at all. You add a ring of plain Java around it: inbound ports, an application service, outbound ports and two outbound adapters.

![The test calls inbound ports. The service implements them and uses outbound ports; the adapters implement the outbound ports. A solid arrow is a call at run time; a dashed arrow with a hollow head means "implements".](images/ex2-hexagon.png){width=80%}

## Why a hexagon

In Exercise 1 your tests called `Portfolio` directly. A real program must do more around each sale. It must find Alice's portfolio, ask the market for the current price, run the sale and keep the new state. Someone has to coordinate those steps. That is the job of the **application service**.

The service **coordinates**; the aggregate **decides**. The service never checks shares or cash. If you catch yourself writing `if (quantity > shares)` in the service, stop: that rule belongs in `Portfolio`, and it is already there.

![One sale through the ports. The business rules run only inside Portfolio.](images/ex2-sell-sequence.png){width=86%}

An **inbound port** (package `port.in`; other books say *input* or *driving* port) is a use case seen from outside, for example `SellStockUseCase`. Callers depend on that interface, never on the class behind it. Today the caller is your test. In Exercise 3 it will be a REST controller.

An **outbound port** (package `port.out`; also called an *output* or *driven* port) is something the application needs, written in its own words: `PortfolioPort` loads and saves a portfolio, and `StockPriceProviderPort` gives a price. The core owns these interfaces. They say nothing about tables, SQL or HTTP.

This is **dependency inversion**. At run time the call goes out: the service calls an adapter. In the source code the arrow points in: the adapter imports the port. So the core compiles without any adapter, and in Exercise 3 you can plug in a database without touching the service.

Compare it with the Internet Applications Laboratory course (IAL in English, LAI in Catalan). There, your service called a Spring Data repository, so the business code depended on the database library. Here it is the other way round: the database adapter will depend on the business code.

## Steps

### Step 1 — Lay out the packages

Keep working in the same repository. The packages are **feature first, hexagon inside**: `portfolio` is the feature, and the hexagon lives inside it, as in HexaStock. Do not move anything that is already in `domain`.

```{label="Project layout after Exercise 2"}
src/main/java/cat/tecnocampus/sellstocks/portfolio/
├── domain/              Exercise 1, unchanged
├── application/
│   ├── port/in/         the five ...UseCase interfaces,
│   │                    PortfolioNotFoundException
│   ├── port/out/        PortfolioPort, StockPriceProviderPort
│   └── service/         PortfolioService
└── adapter/out/
    ├── memory/          InMemoryPortfolioRepository
    └── price/           FixedStockPriceAdapter

src/test/java/cat/tecnocampus/sellstocks/
├── architecture/        HexagonalArchitectureTest
└── portfolio/
    ├── domain/          your Exercise 1 acceptance tests, unchanged
    ├── application/     PortfolioUseCasesTest
    └── adapter/out/     memory/InMemoryPortfolioRepositoryTest
                         price/FixedStockPriceAdapterTest
```

### Step 2 — Write the inbound ports

Write one interface per use case. They take and return domain types, never strings or JSON. In Exercise 3 the REST adapter translates JSON into these types.

| Inbound port | Method | Outbound ports it uses |
|----------------------------|--------------------------------------------|----------------------------|
| `CreatePortfolioUseCase` | `Portfolio createPortfolio(String ownerName)` | `PortfolioPort` |
| `GetPortfolioUseCase` | `Portfolio getPortfolio(PortfolioId portfolioId)` | `PortfolioPort` |
| `DepositUseCase` | `void deposit(PortfolioId portfolioId, Money amount)` | `PortfolioPort` |
| `BuyStockUseCase` | `void buyStock(PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity)` | `PortfolioPort`, `StockPriceProviderPort` |
| `SellStockUseCase` | `SellResult sellStock(PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity)` | `PortfolioPort`, `StockPriceProviderPort` |

Add `PortfolioNotFoundException` to the same package. It extends `RuntimeException`, and its message is `Portfolio not found with id: <id>`. It is not a domain exception: the aggregate knows nothing about storage, so "not found" is the application's answer. It lives next to the inbound ports because it is part of their contract. A caller can catch it without knowing the service.

### Step 3 — Write the outbound ports

Use exactly these names. The JPA adapter in Exercise 3 and the lock in Exercise 4 build on them.

```{label="application/port/out: the two outbound ports"}
// PortfolioPort.java
package cat.tecnocampus.sellstocks.portfolio.application.port.out;

public interface PortfolioPort {

    Optional<Portfolio> getPortfolioById(PortfolioId portfolioId);

    void savePortfolio(Portfolio portfolio);
}

// StockPriceProviderPort.java, in the same package
public interface StockPriceProviderPort {

    Price fetchStockPrice(Ticker ticker);
}
```

Three design choices hide in these few lines:

- **One port per aggregate.** `PortfolioPort` loads and saves the whole `Portfolio`, with its holdings and lots. There is no `HoldingPort` and no `LotPort`. Nobody outside the aggregate can save half a sale.
- **`Optional`, not an exception.** For storage, "no such portfolio" is a normal answer. The service decides that it is an error.
- **The price comes in from outside.** The domain still never asks for a price. The service asks the port, then passes the price to `Portfolio.sell`, as your tests did in Exercise 1.

### Step 4 — Two in-memory adapters

Both adapters are small, plain Java classes. Each one implements one outbound port.

- `InMemoryPortfolioRepository` keeps a `ConcurrentHashMap<PortfolioId, Portfolio>`. Do not make it `final`: a test will extend it in Step 5.
- `FixedStockPriceAdapter` keeps a map of prices and has one extra method, `setPrice(Ticker, Price)`, for tests. A ticker without a price throws `IllegalStateException` with the message `No price set for ticker: MSFT`. A set-up mistake should fail loudly, never return an invented price.

Give each adapter two tests. For the repository: a saved portfolio is found by its id, and an unknown id gives an empty `Optional`. For the prices: the last price set wins, and a ticker without a price fails.

### Step 5 — The application service, test first

Start with `PortfolioUseCasesTest`. It builds the hexagon with plain constructors, then talks to the service only through inbound-port types. The place that picks the adapters and plugs them in is called the **composition root**. Today it is your test. In Exercise 3 it will be a Spring configuration class.

```{.long label="PortfolioUseCasesTest: assemble the hexagon"}
private static final Ticker AAPL = Ticker.of("AAPL");

private InMemoryPortfolioRepository portfolios;
private FixedStockPriceAdapter prices;

// The test only sees the inbound ports, as a controller will
private CreatePortfolioUseCase createPortfolio;
private GetPortfolioUseCase getPortfolio;
private DepositUseCase deposit;
private BuyStockUseCase buyStock;
private SellStockUseCase sellStock;

@BeforeEach
void assembleTheHexagon() {
    portfolios = new InMemoryPortfolioRepository();
    prices = new FixedStockPriceAdapter();
    wire(new PortfolioService(portfolios, prices));
}

private void wire(PortfolioService service) {
    createPortfolio = service;
    getPortfolio = service;
    deposit = service;
    buyStock = service;
    sellStock = service;
}

/** Alice deposits 1600.00, buys 10 AAPL at 100.00, then 5 at 120.00. */
private PortfolioId alicesBaseline() {
    PortfolioId id = createPortfolio.createPortfolio("Alice").getId();
    deposit.deposit(id, Money.of("1600.00"));
    prices.setPrice(AAPL, Price.of("100.00"));
    buyStock.buyStock(id, AAPL, ShareQuantity.of(10));
    prices.setPrice(AAPL, Price.of("120.00"));
    buyStock.buyStock(id, AAPL, ShareQuantity.of(5));
    return id;
}

@Test
@DisplayName("Alice sells 12 AAPL at 150.00")
void alicesSale() {
    PortfolioId id = alicesBaseline();
    prices.setPrice(AAPL, Price.of("150.00"));

    SellResult result = sellStock.sellStock(id, AAPL, ShareQuantity.of(12));

    assertThat(result.proceeds()).isEqualTo(Money.of("1800.00"));
    assertThat(result.costBasis()).isEqualTo(Money.of("1240.00"));
    assertThat(result.profit()).isEqualTo(Money.of("560.00"));
}
```

Now write `PortfolioService` until the test passes. Every use case has the same shape as the sale pictured in *Why a hexagon*: load, ask the price if needed, make one call to `Portfolio`, save.

Some hints, not code:

- `PortfolioService` implements all five inbound ports. Its constructor takes the two outbound ports and nothing else.
- No annotation, and no `new` of any adapter.
- A private helper loads the portfolio, or throws `PortfolioNotFoundException`.
- Do not catch domain exceptions. Let them pass through unchanged; in Exercise 3 the REST adapter turns them into HTTP errors.

Then add the other tests. Do **not** repeat AC-01 to AC-24: the Exercise 1 tests already cover the rules. These tests check the **coordination**: the right portfolio, the right price, the change saved, errors passed through.

| Group | Tests |
|----------|--------------------------------------------------------|
| Create, read, deposit | a new portfolio is stored and empty; an unknown id gives `PortfolioNotFoundException`; a deposit is kept |
| Buy | Alice's baseline gives cash 0.00 and lots 10 @ 100.00, 5 @ 120.00; buying without cash gives `InsufficientFundsException` and changes nothing; an unknown portfolio |
| Sell | Alice's sale above; reading again gives cash 1800.00 and one lot, 3 @ 120.00; selling 16 changes nothing; selling MSFT gives `HoldingNotFoundException`; selling 0 gives `InvalidQuantityException`; an unknown portfolio |

::: note
**Set a price for every ticker you trade,** even in a test that expects a rejection. The service asks the price port before `Portfolio` decides anything. Without a price for MSFT, the "not held" test fails with `IllegalStateException` instead of `HoldingNotFoundException`.
:::

**A trap in the in-memory adapter.** It hands back the same object it stored. So if your service forgets `savePortfolio` after a sale, every test above still passes. A database adapter would lose the sale. Catch it now with a test-only adapter that counts saves. Keep it as a static class of the test, and put the tests that use it in a `@Nested` class that wires the service again:

```{.long label="PortfolioUseCasesTest: a counting adapter in a @Nested class"}
static class CountingPortfolioRepository
        extends InMemoryPortfolioRepository {
    int saves;

    @Override
    public void savePortfolio(Portfolio portfolio) {
        saves++;
        super.savePortfolio(portfolio);
    }
}

@Nested
class Saving {
    CountingPortfolioRepository counting = new CountingPortfolioRepository();

    @BeforeEach   // runs after the outer @BeforeEach
    void useTheCountingAdapter() {
        wire(new PortfolioService(counting, prices));
    }

    @Test
    void aRejectedSaleIsNotSaved() {
        PortfolioId id = alicesBaseline();   // create, deposit, buy, buy
        assertThat(counting.saves).isEqualTo(4);
        // set the price, sell 16, expect ConflictQuantityException,
        // then check that saves is still 4
    }

    // everyChangeIsSaved: the same baseline, then a successful sale: 5 saves
}
```

### Step 6 — Let the build guard the hexagon

The compiler cannot stop the service from creating an adapter, or an adapter from calling the service. ArchUnit can. Switch the Exercise 1 dependency to the JUnit 5 flavor, which gives you `@AnalyzeClasses` and `@ArchTest`. It works with JUnit Jupiter 6.

```{label="pom.xml: replace the archunit dependency"}
<dependency>
    <groupId>com.tngtech.archunit</groupId>
    <artifactId>archunit-junit5</artifactId>
    <version>${archunit.version}</version>
    <scope>test</scope>
</dependency>
```

Replace `DomainArchitectureTest` with `HexagonalArchitectureTest`. Here is the skeleton:

```{.long label="HexagonalArchitectureTest: the skeleton"}
package cat.tecnocampus.sellstocks.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "cat.tecnocampus.sellstocks",
                importOptions = ImportOption.DoNotIncludeTests.class)
class HexagonalArchitectureTest {

    private static final String ROOT = "cat.tecnocampus.sellstocks";
    private static final String DOMAIN = ROOT + "..domain..";
    private static final String APPLICATION = ROOT + "..application..";
    private static final String ADAPTER = ROOT + "..adapter..";

    // one @ArchTest field per rule
}
```

Each rule is a `static final` field. Here is Rule 3:

```{label="HexagonalArchitectureTest: Rule 3"}
@ArchTest
static final ArchRule rule3_applicationDoesNotKnowAdapters =
        noClasses().that().resideInAPackage(APPLICATION)
                .should().dependOnClassesThat().resideInAPackage(ADAPTER)
                .as("Rule 3: the application does not know the adapters")
                .because("the service talks to ports; which adapter "
                        + "is plugged in is decided outside");
```

Write the other seven rules yourself. Rules 1 and 8 are your two Exercise 1 rules, moved here.

| # | Rule | What it forbids |
|---|-------------------------------------|------------------------------------------|
| 1 | The domain is plain Java | a domain class using anything outside `java..` and the domain |
| 2 | The domain does not know the application or the adapters | a domain class using `..application..` or `..adapter..` |
| 3 | The application does not know the adapters | the service creating or holding an adapter |
| 4 | The application uses no framework | an application class using anything outside `java..`, the domain and the application |
| 5 | Outbound ports are interfaces | a class in `application.port.out` |
| 6 | Every use case is an interface in `application.port.in` | a `...UseCase` that is a class, or lives elsewhere |
| 7 | Adapters never use the application service class | an adapter holding a `PortfolioService` |
| 8 | No `double` or `float` field in the domain | money as floating point |

Useful pieces: `onlyDependOnClassesThat()`, `beInterfaces()`, `haveSimpleNameEndingWith("UseCase")` and `andShould()`.

Three things go wrong often:

- **Leave out `DoNotIncludeTests`** and Rules 1, 3 and 4 fail on your own tests. Tests may know every adapter: they build the hexagon.
- **Forget `@ArchTest`** on a field and that rule silently never runs. Check that the report shows 8 runs.
- **Patterns start at `ROOT`.** `"..domain.."` alone also matches a `domain` package inside some library, and Rule 1 would let your domain use it.

![Left: the dependencies you want. Right: the ones each rule forbids.](images/ex2-rules.png){width=86%}

**Prove every rule.** For each rule, add one small class to `src/main` that breaks it, run `./mvnw verify`, read the red message, then delete the class. ArchUnit names the rule, the class and the line (line 0 for a field or an annotation). For example:

```{label="Classes that break a rule (add, watch it fail, delete)"}
// Rule 1, in domain/
public class PortfolioThatUsesJdbc { javax.sql.DataSource dataSource; }

// Rule 3, in application/service/ (Rule 4 fails too)
public class ShortcutService {
    InMemoryPortfolioRepository repository = new InMemoryPortfolioRepository();
}

// Rule 5, in application/port/out/
public class PortfolioCache { }
```

One class may break two rules. That is fine: write both in your README.

### Step 7 — README, commit and tag

Add three sections to your `README.md`.

```{.long label="README.md: Exercise 2 sections"}
## Exercise 2: use cases and ports
| Inbound port       | Method     | Outbound ports it uses                  |
|------------------|------------|---------------------------------------|
| SellStockUseCase | sellStock  | PortfolioPort, StockPriceProviderPort |
| ...              | ...        | ...                                   |

## Exercise 2: tests
| Test class            | What it checks                       | Runs |
|-----------------------|--------------------------------------|------|
| PortfolioUseCasesTest | the five use cases, through adapters | ...  |
| ...                   | ...                                  | ...  |

## Architecture rules checked by the build
| Rule                        | Forbids | How I proved it fails          |
|-----------------------------|---------|--------------------------------|
| 1. The domain is plain Java | ...     | domain class with a DataSource |
| ...                         | ...     | ...                            |
```

```{label="Hand in"}
./mvnw -B -ntp verify
git add .
git commit -m "Exercise 2: put a hexagon around it"
git tag ex2
git push origin main --tags
```

## The rules the build checks

| What must stay true | Checked by |
|-------------------------------------------|---------------------------------------|
| Source dependencies point inwards | ArchUnit Rules 1, 2, 3, 4 and 7 |
| Use cases and outbound ports are interfaces | ArchUnit Rules 5 and 6 |
| Money is never floating point | ArchUnit Rule 8 |
| Every use case loads, changes and saves the aggregate; a rejected change is not saved | `PortfolioUseCasesTest`, with the counting adapter |
| Each adapter keeps its port's promise | the two adapter tests |
| The business rules did not move | the Exercise 1 tests, unchanged |

## Check yourself

::: checks
| # | Check | Required result | Yours |
|--|-----------|-------------------|-----|
| 1 | `./mvnw -B -ntp verify` on a fresh clone | `BUILD SUCCESS`, around 75 test runs, none failing | |
| 2 | `git diff ex1` on the `domain` package of `src/main` | no change at all (a getter you still needed, such as `getId()`, is fine) | |
| 3 | The `<dependencies>` in `pom.xml` | test scope only; no main dependency | |
| 4 | `src/main`: annotations and imports | no annotation except `@Override`; no import outside `java.*` and your own packages | |
| 5 | Through `SellStockUseCase`: Alice sells 12 AAPL at 150.00, then you read the portfolio | 1800.00, 1240.00, 560.00; cash 1800.00; one lot, 3 @ 120.00 | |
| 6 | Sell 16 AAPL through the use case | `ConflictQuantityException`; cash and lots unchanged; still 4 saves | |
| 7 | `getPortfolio` with the id `does-not-exist` | `PortfolioNotFoundException`: "Portfolio not found with id: does-not-exist" | |
| 8 | Delete the `savePortfolio` call after the sale | only the counting test fails | |
| 9 | The fields of `PortfolioUseCasesTest` | inbound ports and the two adapters; no `PortfolioService` field | |
| 10 | Add `ShortcutService` from Step 6 | Rules 3 and 4 fail and name `ShortcutService` | |
| 11 | `HexagonalArchitectureTest` in the test report | 8 runs, one per rule | |
:::

## What to hand in

- Your repository, with the tag `ex2` on the commit you hand in.
- `./mvnw -B -ntp verify` green on that commit.
- A `README.md` with the Exercise 1 sections, plus the table of use cases and ports, the table of tests, and the list of architecture rules with how you proved each one fails.

## Talk about it in class

::: question
You wrote one interface per use case. HexaStock puts `buyStock` and `sellStock` in one `PortfolioStockOperationsUseCase`. What does a caller gain from small interfaces? When would you group them?
:::

::: question
`PortfolioPort` saves a whole `Portfolio`. Why is there no `LotPort`? What could go wrong if the service could save one lot on its own?
:::

::: question
The service asks for the price before `Portfolio` checks anything, so selling 0 shares still calls the market. Would you add a check to the service? Which rule would you then have in two places?
:::

::: question
Rule 1 allows anything under `java..`, including `java.sql` and `java.net.http`. Which parts of the JDK belong in a domain? Write a stricter Rule 1 and check that your domain still passes it.
:::

## Where this is in HexaStock

::: note
HexaStock has the same hexagon inside its `portfolio` feature, with a few differences. Its [`PortfolioPort`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/port/out/PortfolioPort.java) has your two methods plus `createPortfolio` and `getPortfoliosOf`. Every portfolio belongs to a user there, so the use cases take a `UserId` first. Prices come from a second feature, `marketdata`, which owns `StockPriceProviderPort`; the portfolio service calls its `GetStockPriceUseCase`. Its service tests replace the ports with Mockito mocks, where you use small adapters. Its [`ArchitectureRules.java`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java) starts with rules very close to yours, with two numbers swapped: your Rule 3 is its Rule 4, and your Rule 4 is its Rule 3. Read next:

- [Stage 5 of the sell tutorial: coordinate the use case](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md)
- [Dependency inversion through a stock sale](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md) and [wiring and testing](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/dependencyInversion/WIRING-AND-TESTING.md)
- [Architecture map: features first, a hexagon inside](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/ARCHITECTURE-MAP.md) and [from IAL to ISD](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/LAI-TO-DSI.md) (ISD: Information Systems Design)
- [Testing strategy: rules and orchestration](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/testing/01-RULES-AND-ORCHESTRATION.md)
- [ADR-003: hexagonal architecture](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-003-adopt-hexagonal-architecture.md), [ADR-010: ArchUnit fitness tests](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-010-archunit-architecture-fitness-tests.md) and [ADR-017: feature first, hexagonal inside](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md)
:::

## What's next

[Exercise 3](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-3-self-paced-assignment.pdf) plugs in the web and the database: a REST adapter that calls your inbound ports, and a JPA adapter that implements `PortfolioPort`. The domain and the service do not change. A Spring configuration class will call the same constructor that your test calls today.
