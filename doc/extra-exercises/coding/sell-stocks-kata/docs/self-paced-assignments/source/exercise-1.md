---
title: "Exercise 1 — Model the sale"
subtitle: "The domain model of the sell-stocks requirements, in plain Java and test first"
footer: "Sell Stocks Kata — Exercise 1"
lang: en
---

**Goal:** turn the sell-stocks requirements into a `Portfolio` aggregate in plain Java, with one test for every acceptance criterion and no framework at all.

- **You start from:** an empty folder and the two requirement files, `sell-stocks-spec.md` and `domain-class-diagram.puml`.
- **You finish with:** a Maven project whose domain package holds the aggregate, its value objects and its exceptions; a test for each criterion; two architecture rules that the build checks; and the Git tag `ex1`.
- **Time:** a first session (2 h) for Steps 1 to 3: the project, the value objects and AC-01 to AC-09. Then about 4 h for Steps 4 to 7: the rejections, ArchUnit, Part B and the README.

## The kata: one hexagon, four exercises

This kata builds one small application in four exercises. Each exercise adds a ring to the same project, from the inside out. You keep one Git repository for the whole kata, with one tag per exercise.

![You build the domain first. Ports, the application service and the adapters come later.](images/ex1-inside-out.png){width=64%}

| Exercise | What it adds | The architecture idea |
|-------------|------------------------|------------------------|
| **1 Model the sale** | the domain: aggregate, value objects, exceptions | the rules live inside the aggregate; no framework |
| 2 Put a hexagon around it | use-case interfaces, an application service, in-memory adapters | dependency inversion: the core owns its ports |
| 3 Plug in the web and the database | Spring Boot, a REST adapter, a JPA adapter | adapters can be replaced; the core does not move |
| 4 Two sales at the same time | one transaction per use case, a lock on the aggregate | the aggregate is the unit of consistency |

## Why start with the domain

The domain is the code that changes when the business changes. The web and the database change for technical reasons. If you start in the middle, the business rules get a home before anything else can push them around.

**The aggregate.** `Portfolio` is the aggregate root. It owns the cash balance and one `Holding` per ticker; each holding owns one `Lot` per purchase. A sale must change the lots and the cash together. So every change enters through a public method of `Portfolio`, and the root keeps the rules true.

![Code outside the domain package can only call the root.](images/ex1-aggregate-door.png){width=80%}

These rules are the aggregate's *invariants*. Inside the aggregate there is one place to read them, one place to test them, and no way around them. If the FIFO loop lived in a service class, the next service that touches lots would have to copy it, or could forget it.

**No framework.** The domain imports only `java.*`. The whole suite runs in under a second, and Exercises 2 to 4 can add the web, the database and locking around it without moving a single business rule.

## The requirements

Copy the two files from `doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/` in the HexaStock repository into a `docs/` folder in yours:

- [`sell-stocks-spec.md`](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/sell-stocks-spec.md): the behavior. Preconditions, the FIFO rule, the money definitions and the acceptance criteria AC-01 to AC-24.
- [`domain-class-diagram.puml`](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/domain-class-diagram.puml): the structure. Classes, fields, methods and relationships. To see it as a picture, open [`domain-class-diagram.png`](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/spec/domain-class-diagram.png). A `~` marks a package-private method.

Read the specification in three passes. First, work out the FIFO examples on paper. Second, group the rejection rules. Third, plan one test per criterion. Most criteria start from **the baseline holding**: Alice, cash 0.00, AAPL bought as 10 shares at 100.00 and then 5 shares at 120.00.

![AC-02: FIFO takes the whole oldest lot, then 2 shares of the next one.](images/ex1-fifo-example.png){width=74%}

The specification is the contract for this kata. One rule differs from HexaStock: here, selling the last share removes the holding (AC-22). HexaStock keeps an empty one.

## Steps

### Step 1 — Create the project

Create a Git repository with `git init -b main`, and an empty one on GitHub as its `origin`: every exercise ends with a push. Start with this `pom.xml`: it has no parent and no main dependency. JUnit, AssertJ and the two plugins use the versions that Spring Boot 4.2.1 manages, and ArchUnit the version HexaStock uses. So nothing changes version when Exercise 3 makes Spring Boot the parent and you delete these version lines.

```{.long label="pom.xml"}
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
                             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>cat.tecnocampus</groupId>
    <artifactId>sell-stocks-kata</artifactId>
    <version>1.0-SNAPSHOT</version>
    <name>Sell stocks kata</name>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <junit-jupiter.version>6.1.3</junit-jupiter.version>
        <assertj.version>3.27.7</assertj.version>
        <archunit.version>1.5.1</archunit.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.junit</groupId>
                <artifactId>junit-bom</artifactId>
                <version>${junit-jupiter.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <!-- No main dependencies: the domain is plain Java -->
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <version>${assertj.version}</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>com.tngtech.archunit</groupId>
            <artifactId>archunit</artifactId>
            <version>${archunit.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.16.0</version>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.6.1</version>
            </plugin>
        </plugins>
    </build>
</project>
```

Copy `mvnw`, `mvnw.cmd` and `.mvn/wrapper/` from HexaStock, and add a `.gitignore` with `target/` and your IDE files. On Windows, also run `git add --chmod=+x mvnw` once, so that `./mvnw` works on macOS and Linux. By the end of the exercise your project looks like this. The tests share the domain's package because AC-18 and AC-19 create and reduce a single `Lot`, and those methods are not public.

```{label="Project layout"}
sell-stocks-kata/
├── pom.xml, mvnw, mvnw.cmd, .mvn/wrapper/
├── README.md
├── docs/            sell-stocks-spec.md, domain-class-diagram.puml
└── src/
    ├── main/java/cat/tecnocampus/sellstocks/portfolio/domain/
    └── test/java/cat/tecnocampus/sellstocks/
        ├── architecture/       DomainArchitectureTest
        └── portfolio/domain/   SellStocksAcceptanceTest
                                BuyStocksAcceptanceTest
```

Check that the empty project builds with `./mvnw -B -ntp verify`.

### Step 2 — Value objects first

Write the tests for AC-11, AC-14, AC-20 and AC-21 first. They touch only value objects, so they are the easiest place to start the red, green, refactor rhythm. A compile error counts as red.

**Value objects and entities.** A value object has no identity: two `Money` of 10.00 are the same value, so a `record` fits. `Holding` and `Lot` are entities: each has an id and changes over time, as a lot's remaining shares go down.

Write each value object as a `record` that checks its input in the compact constructor. Give each one a static `of(...)` factory, because the test snippets below use it.

- `Money`: a `BigDecimal` with scale 2, `HALF_UP`. It may be zero or negative: a loss is a negative profit.
- `Price`: scale 2, `HALF_UP`, and strictly positive after rounding, so `0.004` is refused.
- `ShareQuantity`: an `int`, never negative. Zero is allowed (an empty lot has zero shares left), but selling or buying zero is refused.
- `Ticker`: matches `^[A-Z]{1,5}$`, with the two exact messages of AC-20.
- `PortfolioId`, `HoldingId`, `LotId`: records around a non-blank `String`. `generate()` makes a random UUID; `of(String)` accepts any non-blank text, so later tests can use `PortfolioId.of("p-1")`.

Every rejection is a domain exception. Write an abstract `DomainException` that extends `RuntimeException`, and these subclasses:

| Exception | Thrown when | Criteria |
|----------------------------|-------------------------------------|-------------------|
| `InvalidQuantityException` | a quantity is negative, or zero where shares must move | AC-10, 11, 15, 19, 24 |
| `InvalidAmountException` | a price is not positive | AC-14 |
| `InvalidTickerException` | a ticker is empty or malformed | AC-20 |
| `ConflictQuantityException` | a sale or a lot reduction asks for more shares than there are | AC-12, 16, 18 |
| `HoldingNotFoundException` | the portfolio does not hold the ticker | AC-13, 17, 22, 24 |

A value that no user can send, such as a blank id, is a mistake in the program: throw `IllegalArgumentException`.

Build each message from the raw values (`value()`, `amount()`), or override `toString()`. A record's default `toString()` prints `ShareQuantity[value=15]`, and the specification expects `Available: 15`.

::: note
**Exact money.** `new BigDecimal("1200").equals(new BigDecimal("1200.00"))` is `false`, because the scale is part of the value. Set the scale to 2 in the compact constructor, and the record's `equals` becomes exact: `assertThat(money).isEqualTo(Money.of("1200.00"))` just works. No tolerances, no `double`.
:::

AC-20 has two different messages, so it needs two parameterized tests. `@ValueSource` cannot hold `null`; `@NullAndEmptySource` adds `null` and `""` for you.

```{.long label="Parameterized tests for AC-20"}
@ParameterizedTest(name = "\"{0}\"")
@ValueSource(strings = {"aapl", "Aapl", "TOOLONG", "123", "AA1", "A-B"})
@DisplayName("AC-20 Rejected: malformed ticker")
void ac20_malformedTickerIsRejected(String symbol) {
    assertThatThrownBy(() -> Ticker.of(symbol))
            .isInstanceOf(InvalidTickerException.class)
            .hasMessage("Invalid ticker: " + symbol);
}

@ParameterizedTest(name = "\"{0}\"")
@NullAndEmptySource
@ValueSource(strings = {"   "})
@DisplayName("AC-20 Rejected: empty ticker")
void ac20_emptyTickerIsRejected(String symbol) {
    assertThatThrownBy(() -> Ticker.of(symbol))
            .isInstanceOf(InvalidTickerException.class)
            .hasMessage("Ticker cannot be empty");
}
```

### Step 3 — The baseline and the first sale

Every sell test starts from the baseline holding. Build it in `@BeforeEach` through the public methods of `Portfolio` only, the same way code outside the aggregate will. Here are the imports, the fixture and one finished test. Use it as the pattern, and name every test after its criterion.

```{.long label="SellStocksAcceptanceTest: the pattern"}
package cat.tecnocampus.sellstocks.portfolio.domain;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DisplayName("Sell stocks: acceptance criteria")
class SellStocksAcceptanceTest {

    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker MSFT = Ticker.of("MSFT");

    private Portfolio portfolio;

    /** Alice, cash 0.00, AAPL lots 10 @ 100.00 then 5 @ 120.00. */
    @BeforeEach
    void baselineHolding() {
        portfolio = Portfolio.create("Alice");
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
        portfolio.buy(AAPL, ShareQuantity.of(5), Price.of("120.00"));
    }

    /** Each lot as (remaining, initial, unit price), oldest first. */
    private void assertAaplLots(Tuple... expected) {
        assertThat(portfolio.getHolding(AAPL).getLots())
            .extracting(Lot::getRemainingShares,
                        Lot::getInitialShares, Lot::getUnitPrice)
            .containsExactly(expected);
    }

    private static Tuple lot(int remaining, int initial, String price) {
        return tuple(ShareQuantity.of(remaining),
                     ShareQuantity.of(initial), Price.of(price));
    }

    @Test
    @DisplayName("AC-02 Sale across multiple lots, emptied lot removed")
    void ac02_saleConsumedAcrossMultipleLots() {
        SellResult result = portfolio.sell(
                AAPL, ShareQuantity.of(12), Price.of("150.00"));

        assertThat(result.proceeds()).isEqualTo(Money.of("1800.00"));
        assertThat(result.costBasis()).isEqualTo(Money.of("1240.00"));
        assertThat(result.profit()).isEqualTo(Money.of("560.00"));
        assertAaplLots(lot(3, 5, "120.00"));
    }
}
```

The test checks the state that is left (the lots), not only the `SellResult` that comes back.

Now write `Portfolio`, `Holding` and `Lot` until AC-01 to AC-09 pass. Some hints, not code:

- `Holding` keeps its lots in a list, oldest first; buying appends a lot at the end.
- Selling walks the list from the front: take the smaller of "shares left in this lot" and "shares still to sell", add that lot's cost, reduce the lot, and remove it when it is empty.
- Let the `SellResult` record refuse a profit that is not proceeds minus cost basis, also with `IllegalArgumentException`. Then AC-09 holds for every result that can exist.
- `Portfolio.sell` adds the proceeds to the cash, and removes the holding once its last share is sold.
- Only `Portfolio` has public methods that change state. The changing methods of `Holding` and `Lot` are package-private (`~` in the class diagram), and getters such as `getLots()` return copies (`List.copyOf`).
- Give `Portfolio` the getters `getId()` and `getHoldings()` (a copy) too. The class diagram does not show them, and Exercise 2 needs them.

### Step 4 — A rejected call changes nothing

Add AC-10 to AC-24. The most important ones check the state *after* a rejection. When a sale of 16 shares fails, the lots and the cash must be exactly as before (AC-16). The safe design is **check everything first, then change**: make sure the sale can succeed before you touch the first lot.

Watch the order in AC-15: the quantity is checked before the holding is looked up. And in AC-24, a rejected purchase must not leave an empty holding behind.

### Step 5 — Let the build guard the domain

Today the compiler keeps Spring out of your domain, because the `pom.xml` has no main dependency. From Exercise 3 on, Spring Boot and JPA will be on the classpath, and a stray import will compile. An ArchUnit test turns the architecture into a rule that the build checks.

```{.long label="DomainArchitectureTest: the first rule"}
package cat.tecnocampus.sellstocks.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

class DomainArchitectureTest {

    private static final String ROOT = "cat.tecnocampus.sellstocks";
    private static final String DOMAIN = ROOT + "..domain..";

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);
    }

    @Test
    void domainIsPlainJava() {
        classes().that().resideInAPackage(DOMAIN)
                .should().onlyDependOnClassesThat()
                .resideInAnyPackage("java..", DOMAIN)
                .because("the domain must not know any framework, "
                        + "database or web library")
                .check(production);
    }
}
```

`DO_NOT_INCLUDE_TESTS` matters here: your test classes share the domain package, and they use AssertJ.

Write the second rule yourself: no field declared in the domain has the type `double`, `float`, `Double` or `Float`. Start from `noFields().that().areDeclaredInClassesThat().resideInAPackage(DOMAIN)`, then chain `.should().haveRawType(double.class)` and `.orShould()`.

Then break each rule on purpose and watch the build fail. Add `private double fee;` to `Lot`. Then make `Money` call a helper class in another package, such as `cat.tecnocampus.sellstocks.common`. Undo both. You can only trust a rule you have seen fail.

::: note
ArchUnit fails a rule that matches no classes at all. Add this test once your first domain class exists.
:::

### Step 6 — Part B: buying costs money

So far `buy` only adds a lot; the cash does not move. In real life a purchase is paid for. The product owner has taken these decisions:

| # | Business decision |
|----|----------------------------------------------|
| D1 | A purchase is paid from the cash balance: the balance goes down by quantity × price. |
| D2 | `Portfolio` gets `deposit(Money amount)`, which adds cash. The amount must be positive; otherwise `InvalidAmountException`, and nothing changes. |
| D3 | If the cost is more than the balance, the purchase is refused with a new `InsufficientFundsException`, message `Insufficient funds. Available: <balance>, Required: <cost>`. Nothing changes: no cash moves, no lot, no holding. Spending exactly the whole balance is allowed. |
| D4 | A successful purchase appends one new lot at the end of the holding's list. It never merges with an older lot. |
| D5 | The checks you already have still apply: positive quantity, valid ticker, positive price. |

A purchase now changes two things, the cash and the lots, and they must change together or not at all. That is why the cash and the holdings live in one aggregate. If the cash were in a separate `Account` aggregate, one purchase would touch two aggregates and need two saves; a crash between them would leave shares that nobody paid for. Exercise 4 makes the same point with two sales at once.

Work in this order:

1. **Criteria first.** In your README, write rows BUY-01, BUY-02 and so on, with the same columns as the specification: starting context, action, and expected result with exact numbers.
2. **Tests next.** Write one test per row in `BuyStocksAcceptanceTest`, named after it. Run them and watch them fail.
3. **Code last.** Change `Portfolio` until they pass.

Your rows must cover at least:

- a positive deposit, and a zero and a negative one;
- a first purchase: deposit 1000.00, buy 5 AAPL at 100.00. Cash 500.00, one lot of 5 at 100.00;
- a second purchase: then buy 3 AAPL at 110.00. Cash 170.00, lots 5 at 100.00 then 3 at 110.00;
- not enough cash: with cash 500.00, buy 4 AAPL at 130.00;
- not enough cash for a new ticker, which must leave no holding;
- spending the whole balance, and buying zero shares.

The first row looks like this:

| ID | Starting context | Action | Expected result | Test |
|-----------|---------------|---------------|-------------|------------------------------|
| BUY-01 | New portfolio, cash 0.00 | Deposit 1000.00 | Cash 1000.00 | `buy01_depositIncreasesCash` |

**Expect red.** Run the whole suite after the change. Every test in `SellStocksAcceptanceTest` now fails, even the value-object ones, because the `@BeforeEach` fixture runs before each test. The message is `Insufficient funds. Available: 0.00, Required: 1000.00`. The domain is right: the fixture asks Alice to buy shares with no cash. Fix the fixture, not the domain and not a single sell assertion:

```{label="SellStocksAcceptanceTest, @BeforeEach in Part B"}
portfolio = Portfolio.create("Alice");
portfolio.deposit(Money.of("1600.00"));   // exactly the cost of both lots
portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
portfolio.buy(AAPL, ShareQuantity.of(5), Price.of("120.00"));
```

After the two purchases the cash is 0.00 again: the baseline the specification describes.

### Step 7 — README, commit and tag

Your `README.md` says how to build, and maps every requirement to its test.

```{.long label="README.md skeleton"}
# Sell stocks kata

## Build
./mvnw -B -ntp verify

## Exercise 1: acceptance criteria and tests
| Criterion | Test                                     |
|-----------|------------------------------------------|
| AC-01     | ac01_saleConsumedEntirelyFromASingleLot  |
| ...       | ...                                      |

## Exercise 1, Part B: buy criteria
| ID | Starting context | Action | Expected result | Test |
|----|------------------|--------|-----------------|------|

## Architecture rules checked by the build
- The domain depends only on java.. and on itself.
- ...
```

```{label="Hand in"}
./mvnw -B -ntp verify
git add .
git commit -m "Exercise 1: model the sale"
git tag ex1
git push origin main --tags
```

## The rules the build checks

| Rule | Checked by |
|-----------------------------------------|----------------------------|
| Every acceptance criterion, AC-01 to AC-24, and every BUY row | `SellStocksAcceptanceTest`, `BuyStocksAcceptanceTest` |
| The domain depends only on `java..` and on itself | ArchUnit, first rule |
| No domain field is `double` or `float` | ArchUnit, second rule |
| Code outside the domain package changes holdings and lots only through `Portfolio` | the compiler: package-private methods |
| Money is exact | `Money`: `BigDecimal`, scale 2, `HALF_UP` |

## Check yourself

::: checks
| # | Check | Required result | Yours |
|--|-----------|-------------------|-----|
| 1 | `./mvnw -B -ntp verify` on a fresh clone | `BUILD SUCCESS`, around 50 test runs, none failing | |
| 2 | Each of AC-01 to AC-24 | has a test whose name starts with its ID | |
| 3 | Sell 12 of the baseline at 150.00 | proceeds 1800.00, cost basis 1240.00, profit 560.00; one lot left, 3 of 5 at 120.00 | |
| 4 | Sell 16 of the baseline | `ConflictQuantityException`, "Not enough shares to sell. Available: 15, Requested: 16"; lots and cash unchanged | |
| 5 | Sell 0 MSFT | `InvalidQuantityException`, not `HoldingNotFoundException` | |
| 6 | Call `lot.reduce(...)` from a class in another package | does not compile | |
| 7 | Call `clear()` on the list that `getLots()` returns | `UnsupportedOperationException`; the lots are safe | |
| 8 | Add `private double fee;` to `Lot` | the build fails on the second ArchUnit rule | |
| 9 | With cash 500.00, buy 4 AAPL at 130.00 | `InsufficientFundsException`; cash still 500.00, no new lot | |
| 10 | The sell fixture | deposits exactly 1600.00; the cash is 0.00 after both purchases | |
:::

## What to hand in

- Your repository, with the tag `ex1` on the commit you hand in.
- `./mvnw -B -ntp verify` green on that commit.
- A `README.md` with how to build, the table from criteria to tests, your BUY rows with their tests, and the list of architecture rules.

## Talk about it in class

::: question
`Lot.reduce` is package-private. Imagine the application service of Exercise 2 could call it. Which rule of the aggregate could it break, and which of your tests would notice?
:::

::: question
In Exercise 3 the portfolio lives in a database. Is "check first, then change" still enough to make sure a rejected sale changes nothing? What else do you need?
:::

::: question
The whole portfolio, with every holding and every lot, is one aggregate. Why is that good for a sale? What could go wrong when Alice has 5,000 lots?
:::

::: question
Two people sell 10 of Alice's 15 AAPL shares at the same moment. Each loads its own copy of the portfolio, and both copies say yes. What is the final state? Keep your answer for Exercise 4.
:::

## Where this is in HexaStock

::: note
HexaStock has the same aggregate. `Portfolio`, `Holding`, `Lot` and `SellResult` are in [`portfolio.domain`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/Portfolio.java), and the value objects are in `shared.domain`. Its ArchUnit Rule 1 is the same as your first rule in Step 5 ([`ArchitectureRules.java`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/architecture/ArchitectureRules.java)). Read next:

- [Stage 2 of the sell tutorial: model and test the aggregate](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md)
- [Stage 3: follow the FIFO algorithm](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/SELL-STOCK-03-FIFO.md)
- [Aggregates: choose a consistency boundary](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/aggregates/01-CONSISTENCY-BOUNDARY.md) and [why depleted lots are removed](https://github.com/alfredorueda/HexaStock/blob/main/doc/Remove%20Lots%20with%20Zero%20Remaining%20Quantity%20from%20Portfolio%20Aggregate.md)
- [ADR-007: keep the domain free of frameworks](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-007-domain-module-zero-framework-dependencies.md) and [ADR-011: FIFO lot accounting in the domain](https://github.com/alfredorueda/HexaStock/blob/main/doc/architecture/adr/ADR-011-fifo-lot-accounting-for-stock-sales.md)
- [Lesson: let the build guard the boundaries](https://github.com/alfredorueda/HexaStock/blob/main/doc/learning/LESSON-GUARD-THE-BOUNDARIES.md)
:::

## What's next

[Exercise 2](https://github.com/alfredorueda/HexaStock/blob/main/doc/extra-exercises/coding/sell-stocks-kata/docs/self-paced-assignments/exercise-2-self-paced-assignment.pdf) puts a hexagon around this domain: use-case interfaces, an application service that owns its ports, and in-memory adapters. The business rules you wrote today stay exactly where they are.
