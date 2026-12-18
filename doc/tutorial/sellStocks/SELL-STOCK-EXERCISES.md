---
description: Exercise 7, a new price provider, is the first lab of the course. The other exercises are optional practice for each stage of the Sell Stock tutorial.
---

# HexaStock: Sell-Stock Exercises

These exercises accompany the [Sell Stock Tutorial](SELL-STOCK-TUTORIAL.md). [Exercise 7](#exercise-7-add-a-third-stock-price-provider-adapter-prove-the-hexagon-works), a new price provider, is the **first lab of the course**. The others are optional practice: choose one per session after the relevant stage. The first four are short reasoning tasks; Exercise 5 is a longer coding task.

![After Stage 3: Exercises 2 and 6. After Stage 5: Exercise 1. After Stage 7: Exercise 4. After Stage 8: Exercise 3. After Stage 9: Exercises 5 and 7, the coding tasks](../../../.gitbook/assets/sell-exercise-menu.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-exercise-menu.svg)

{% hint style="warning" %}

**Exercises 5 and 7 are extensions, not descriptions of current behaviour.** Work in a separate practice copy. In particular, Exercise 5 changes the specification: selling 12 of 15 shares would be rejected by its new percentage rule, so the original FIFO-2 acceptance example must be revised or retained in the baseline version.

{% endhint %}

---

## Exercise 1: Trace the Buy Flow
**Type:** Execution Understanding / Documentation · **After:** [Stage 5](SELL-STOCK-05-ORCHESTRATION.md)

**Goal:** Understand how the `buyStock` use case mirrors the `sellStock` flow.

**What to deliver:**
- [ ] A written document (following [Stages 4–6 of the learning path](SELL-STOCK-04-HTTP-AND-PORTS.md)) that traces the complete execution path for buying stocks
- [ ] Include: REST endpoint → Controller → Inbound Port → Application Service → Domain Model → Persistence
- [ ] Identify which classes validate business rules and where ACID guarantees are enforced
- [ ] Note one key difference between buy and sell operations
- [ ] Pay attention to how `ShareQuantity`, `Price`, `Money`, and `Ticker` flow through the layers

---

## Exercise 2: Identify Aggregate Boundaries
**Type:** Reasoning / Explanation · **After:** [Stage 3](SELL-STOCK-03-FIFO.md)

**Goal:** Understand why Portfolio is the aggregate root and what it protects.

**What to deliver:**
- [ ] A written explanation (300-500 words) answering:
  - Why is `Portfolio` the aggregate root instead of `Holding` or `Lot`?
  - What invariants would break if `Holding` were exposed as a separate aggregate?
  - Why must balance (`Money`) updates and holding modifications happen together atomically?
  - What stops a service from calling `holding.sell(...)` directly, and why is that method package-private rather than `private`?
- [ ] Use concrete examples from the sell operation to support your reasoning

---

## Exercise 3: Map Domain Exceptions to HTTP Status Codes
**Type:** Reasoning / Design · **After:** [Stage 8](SELL-STOCK-08-ERRORS.md)

**Goal:** Understand how domain exceptions become HTTP responses.

**What to deliver:**
- [ ] A table mapping each domain exception to its appropriate HTTP status code
- [ ] For each mapping, explain WHY that status code is correct (not just "because that's what the code does")

**Tip:** after you write your table, compare it with the code. Three handlers do the mapping, one per package: `PortfolioExceptionHandler` (`portfolio.adapter.in.web`), `MarketDataExceptionHandler` (`marketdata.adapter.in.web`) and `SharedExceptionHandler` (`shared.adapter.in.web`).

---

## Exercise 4: Explain the Role of @Transactional
**Type:** Reasoning / Explanation · **After:** [Stage 7](SELL-STOCK-07-CONSISTENCY.md)

**Goal:** Understand when and why Spring transactions are needed.

**What to deliver:**
- [ ] A written explanation answering:
  - Why is `@Transactional` on the application service, not the domain model?
  - What would happen if `portfolioPort.savePortfolio()` succeeds but `transactionPort.save()` fails?
  - Could the domain model enforce ACID guarantees itself? Why or why not?
- [ ] Propose a scenario where transaction management might fail and explain the consequences

---

## Exercise 5: Add a Maximum Sell Percentage Invariant

**Type:** Mixed (Design + Coding + Reasoning) · **After:** [Stage 9](SELL-STOCK-09-VERIFICATION.md)

**Goal:** Implement a non-trivial business invariant using Domain-Driven Design principles.

### Business Rules

In a single sell transaction, a portfolio must respect the following rules **per holding (per ticker)**:

#### Rule 1 — Small sells are always allowed

A portfolio may sell **up to 10 shares** (`ShareQuantity.of(10)`) of a holding **without any percentage restriction**, as long as enough shares exist.

#### Rule 2 — Large sells are limited

When selling **more than 10 shares** in a single transaction, the portfolio **cannot sell more than 50% of the shares of the affected holding**.

The percentage is calculated using the number of shares **held before the sale** (`getTotalShares()` returns `ShareQuantity`).

> **Formal rule:**
>
> - If `sharesToSell.value() <= 10` -> allowed
> - If `sharesToSell.value() > 10` -> must satisfy: 
>   sharesToSell.value() <= holdingSharesBefore.value() * 0.50

![Allowed and forbidden sales by shares held and shares to sell, with Examples 1 to 4 plotted; FIFO-2 (12 of 15) falls in the forbidden region](../../../.gitbook/assets/sell-max-sale-rule.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-max-sale-rule.svg)

### Clarifications

* The rule applies **per holding (per ticker)**, not to the whole portfolio.
* The rule is **not** evaluated per lot.
* The invariant must be checked **before any state change occurs**.

### Examples (AAPL)

#### Example 1 — Valid (✅ small sell)

* AAPL holding has `ShareQuantity.of(3)` shares
* Sell request: `ShareQuantity.of(1)`

Result: allowed.

#### Example 2 — Valid (✅ boundary case)

* AAPL holding has `ShareQuantity.of(12)` shares
* Sell request: `ShareQuantity.of(10)`

Result: allowed.

#### Example 3 — Valid (✅ large sell within limit)

* AAPL holding has `ShareQuantity.of(22)` shares
* Sell request: `ShareQuantity.of(11)`

50% of 22 = 11 → allowed.

#### Example 4 — Invalid (❌ large sell exceeding limit)

* AAPL holding has `ShareQuantity.of(20)` shares
* Sell request: `ShareQuantity.of(11)`

50% of 20 = 10 → not allowed.

Result: throw `ExcessiveSaleException`.
No state must change.

### What to Deliver

#### 1. Design Decision (written explanation)

Decide **where this invariant should be implemented**:

* `PortfolioRestController`
* `PortfolioStockOperationsService`
* `Portfolio.sell()`
* `Holding.sell()`

Justify your choice using DDD concepts:

* Aggregate boundaries
* Invariants
* Encapsulation of business rules

#### 2. Implementation (code)

* Enforce the rule in the appropriate domain class
* Introduce a new domain exception: `ExcessiveSaleException` in the `portfolio.domain` package, next to `ConflictQuantityException`
* Ensure the invariant is validated **before any mutation**

#### 3. Test (code)

Write at least some tests proving:

* Selling **10 or fewer** shares always succeeds (if shares exist)
* Selling **more than 10** shares succeeds only if it is **≤ 50%** of the holding
* Selling **more than 10** shares and **exceeding 50%** fails with `ExcessiveSaleException`
* Tests run **without infrastructure** (pure domain unit tests using `ShareQuantity`, `Price`, etc.)

Put the tests in `src/test/java/cat/gencat/agaur/hexastock/portfolio/domain/` and tag the class with `@Tag("fast")`, like `PortfolioTest`. Then run `./mvnw test -Dgroups=fast` (no Docker needed).

#### 4. Reflection (written)

* How would you support a future requirement where the 50% limit is **configurable per portfolio**?
* Would that change **where the invariant lives**? Why or why not?

---

## Exercise 6: Distinguish Value Objects from Entities
**Type:** Reasoning / Explanation · **After:** [Stage 3](SELL-STOCK-03-FIFO.md)

**Goal:** Understand the difference between entities and value objects in DDD.

**What to deliver:**
- [ ] A written explanation (400-600 words) analyzing:
  - Why is `Ticker` a value object while `Lot` is an entity?
  - Why is `Money` a value object while `Portfolio` is an entity?
  - What would happen if `SellResult` had an ID and was persisted as an entity?
  - Why are `PortfolioId`, `HoldingId`, and `LotId` value objects even though they represent identity? (Hint: they are identity *values*, not entities themselves.)
- [ ] Propose converting `Ticker` into an entity with validation rules (e.g., must be uppercase, 1-5 characters). Would this be a good design? Why or why not? (Note: `Ticker` already validates its format at construction time as a Value Object.)

---

## Exercise 7: Add a Third Stock Price Provider Adapter (Prove the Hexagon Works)

> **Lab 1 of the course**

**Type:** Coding + Architecture Validation (Driven Adapter / Outbound Port) · **After:** [Stage 9](SELL-STOCK-09-VERIFICATION.md)

**Goal:** Implement a **new outbound adapter** for market data that plugs into the existing port:

* `src/main/java/cat/gencat/agaur/hexastock/marketdata/application/port/out/StockPriceProviderPort.java`

…and demonstrate that the **domain and application core, as well as the existing REST controllers** remain unchanged.

### Context (what already exists in HexaStock)

HexaStock already has **two** implementations of the same outbound port (`StockPriceProviderPort`) that call external providers (plus `MockFinhubStockPriceAdapter`, which makes up random demonstration prices):

* **Finnhub adapter**
* **AlphaVantage adapter**

They are both **driven adapters** (outbound): the application calls them through the port, and the adapter calls an external HTTP API.

![A new adapter implements StockPriceProviderPort next to the Finnhub and Alpha Vantage adapters; portfolio and marketdata's service stay unchanged](../../../.gitbook/assets/sell-new-price-provider.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-new-price-provider.svg)

Your task is to add **another real-provider adapter**, using a different provider, with the same contract and behavior.

Note that `StockPriceProviderPort.fetchStockPrice(Ticker)` returns a `StockPrice` record containing a `Ticker`, a `Price` value object, and an `Instant`. Your adapter must construct this return value using the proper Value Objects.

### Provider Options (examples)

Choose a currently available provider and check its official documentation for authentication, quote semantics and limits. A live subscription is not necessary for this exercise: HTTP stubs can verify the adapter contract deterministically.

The selected provider must meet these criteria:
* it exposes a "latest price" endpoint,
* it authenticates via API key,
* it returns data you can map to your domain `StockPrice` model (which contains `Price` and `Ticker` value objects).

### What to deliver

#### 1) Implement the new adapter class (and its package)

The adapter belongs to the `marketdata` feature, next to the existing adapters in `src/main/java/cat/gencat/agaur/hexastock/marketdata/adapter/out/provider/`. You can put it in that package or in a sub-package of it, for example:

* `cat.gencat.agaur.hexastock.marketdata.adapter.out.provider.twelvedata`
* or `...marketdata.adapter.out.provider.marketstack`
* or `...marketdata.adapter.out.provider.fmp`

Stay inside `marketdata.adapter.out.provider`. A package such as `marketdata.adapter.out.twelvedata` is not in the list of known layers, so ArchUnit rule 12 fails (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)).

Then implement the port:

```java
package cat.gencat.agaur.hexastock.marketdata.adapter.out.provider.twelvedata;

import cat.gencat.agaur.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import cat.gencat.agaur.hexastock.marketdata.domain.StockPrice;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import java.time.Instant;

public class TwelveDataStockPriceProviderAdapter implements StockPriceProviderPort {

    @Override
    public StockPrice fetchStockPrice(Ticker ticker) {
        // 1) Call provider HTTP API
        // 2) Parse JSON response
        // 3) Map to domain Value Objects:
        //    Price price = Price.of(parsedPrice);
        //    return new StockPrice(ticker, price, Instant.now());
        // 4) Handle errors/rate limits in a consistent way
        throw new UnsupportedOperationException("TODO");
    }
}
```

**Strict rule:**

* ✅ You may add new classes in the adapter layer
* ❌ You must NOT change the port interface
* ❌ You must NOT change the application services (`GetStockPriceService`, `PortfolioStockOperationsService`)
* ❌ You must NOT change the domain (`Portfolio`, `Holding`, `Lot`)
* ❌ You must NOT change the REST controllers

This is the point of the exercise: **only infrastructure changes**.

#### 2) Add configuration to select the provider

Make it possible to switch providers without touching the core code. Use one of these approaches:

**Option A: Spring Profiles (recommended for teaching)**

* `application-finhub.properties` (the existing profile is spelled `finhub`)
* `application-alphaVantage.properties` (match the existing `alphaVantage` profile)
* `application-twelvedata.properties`

Put them in `src/main/resources`. Today the Finnhub and Alpha Vantage settings live in `application.properties`, and each adapter class is switched on by its `@Profile`.

Then activate via:

* `./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa,twelvedata` from the repository root, after `docker compose up -d` (keep a persistence profile active)
* or `--spring.profiles.active=jpa,twelvedata` when launching the packaged application

**Option B: Property-based selection**

* `stock.price.provider=twelvedata`

Then create conditional beans.

Your final result must allow:

* Finnhub (existing)
* AlphaVantage (existing)
* Your new provider (new)

#### 3) API key management (free-tier ready)

* Store the API key in an environment variable or an untracked local configuration file. Committed properties should contain placeholders, not credentials.
* If the key is missing, fail fast with a clear error message.

#### 4) Error handling contract (keep behavior consistent)

Your adapter must handle, at minimum:

* invalid ticker / symbol not found,
* rate limit exceeded (HTTP 429 or provider-specific message),
* provider downtime or network error.

**Deliverable:** a short note describing how your adapter translates those cases into exceptions used by the application (or a consistent exception strategy already present in the codebase).

Hint: the existing adapters throw `ExternalApiException` (`marketdata.domain`), and `MarketDataExceptionHandler` turns it into HTTP 503.

#### 5) Tests (prove the adapter works without breaking the hexagon)

Write one of these:

**Option A (strongly recommended): Adapter unit test with mocked HTTP**

* Use WireMock / MockWebServer. `FinhubStockPriceAdapterTest` (WireMock, tagged `fast`) is a good model.
* Run it alone with `./mvnw test -Dtest=<YourAdapterTest>`.
* Verify:

    * correct URL is called,
    * ticker is passed correctly,
    * response JSON is mapped correctly to `StockPrice` (containing `Price` and `Ticker` value objects).

**Option B: Add a dedicated full-stack test with a stubbed provider**

* Reuse the REST helpers and MySQL setup from `AbstractPortfolioRestIntegrationTest` (in `src/test/java/.../portfolio/adapter/in/web/`). The base class is package-private, so put your test in that package. It uses Testcontainers, so Docker must be running; `./mvnw verify` runs it.
* Activate your adapter instead of `mockfinhub`. The base class turns `mockfinhub` on, and profiles are inherited, so replace them: `@ActiveProfiles(value = {"test", "jpa", "twelvedata"}, inheritProfiles = false)`. Then point your adapter at a local HTTP stub with deterministic quotes.
* Do not import the `@Primary` fixed-price configuration from `PortfolioTradingRestIntegrationTest`: it would bypass your adapter.
* Verify the same sell flow and financial result through HTTP, including the external-provider mapping.

### Proof of Hexagonal Architecture (mandatory explanation)

Write a short explanation (8–12 lines) answering:

1. What changed in the codebase?
2. What did not change? (name concrete packages/classes)
3. Why does the port make this possible?

Also run `./mvnw test -Dgroups=architecture` and show that all architecture rules still pass.

**Expected conclusion:**

> We replaced a driven adapter (infrastructure) while keeping the domain and application core intact, proving that Hexagonal Architecture isolates the core from external dependencies.

### Extra Challenge (optional)

Add a small "provider comparison" markdown note:

* which endpoint you used,
* whether the free tier provides real-time or delayed price,
* what the call limits are.

**Success criteria:** You can sell stocks using your new provider by changing only configuration (profile/property). The use cases and the domain behave exactly the same. `GetStockPriceService` fetches prices only through `StockPriceProviderPort`, and `PortfolioStockOperationsService` only through `GetStockPriceUseCase`. Neither knows the external API.

---

## References

- Cockburn, Alistair. \"Hexagonal Architecture.\" 2005. https://alistair.cockburn.us/hexagonal-architecture/
- Evans, Eric. *Domain-Driven Design: Tackling Complexity in the Heart of Software.* Addison-Wesley, 2003.
- Fowler, Martin. \"AnemicDomainModel.\" *martinfowler.com*, 2003. https://martinfowler.com/bliki/AnemicDomainModel.html
- Haerder, Theo, and Andreas Reuter. \"Principles of Transaction-Oriented Database Recovery.\" *ACM Computing Surveys*, vol. 15, no. 4, 1983, pp. 287–317.
- Vernon, Vaughn. *Implementing Domain-Driven Design.* Addison-Wesley, 2013.

---

**End of Exercises**

Return to the stage map above to choose another task, or revisit the [learning path](SELL-STOCK-TUTORIAL.md). Discussing solutions with peers helps expose assumptions about boundaries and invariants.
