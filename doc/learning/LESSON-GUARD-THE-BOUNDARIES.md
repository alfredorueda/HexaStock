# Lesson: let the build guard the boundaries

**Before you start**, follow the sale through the [application service](../tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md) and the [persistence adapter](../tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md). Find the controller and the repository on the [architecture map](../architecture/ARCHITECTURE-MAP.md).

**Time** · About 45 minutes. Use the `main` branch with JDK 25. You can do the whole lesson without Docker.

**Goal** · Decide where a sale should be coordinated, explain what a persistence port buys you and make ArchUnit catch a dependency that Java accepts.

## 1. The problem

Alice sells 12 shares of AAPL through the web app. The sale works. The portfolio balance, the remaining lots and the transaction history are all correct.

Now imagine a teammate proposes a shortcut. Move the sale workflow from the application service into `PortfolioRestController` and let the controller call the Spring Data JPA repositories directly. Keep the transaction, ownership check and domain rules intact. Assume the HTTP tests still pass.

**Six months later, the team wants to accept sell orders through Kafka too. Which method should the consumer call?**

Calling `Portfolio.sell` would apply the business rules. It would leave the consumer to load the portfolio, obtain the quote, save the changes and record the sale. Calling the controller would make the consumer deal with HTTP concepts such as a request DTO and a `ResponseEntity`.

Before reading on, sketch how you would handle three requests from the team.

1. Accept orders through both HTTP and Kafka without duplicating the sale workflow.
2. Run the same workflow with either the JPA or the MongoDB adapter.
3. Test the order of the steps without starting a web server, a Spring context or a database.

Kafka is a design exercise here. You do not need to install it or write a consumer.

## 2. Where should the sale live?

Separate three responsibilities. You can follow each one in `main`.

| Question | Who answers it? |
|---|---|
| How do we turn an HTTP request into a sell order? | `PortfolioRestController` converts the input, calls the use case and builds the HTTP response. |
| Who coordinates the sale? | `PortfolioStockOperationsService.sellStock` loads the caller’s portfolio, gets a quote and calls the domain. It saves the portfolio and records the sale in one database transaction. |
| Which lots should we consume, and what is the profit? | `Portfolio.sell` delegates the FIFO calculation to `Holding.sell` and updates the portfolio. |

A Kafka consumer could extract the user, portfolio ID, ticker and quantity from a trusted message and call the same use case. It would still have to handle messaging concerns such as duplicate delivery.

### A well-designed layered application can do this too

A [service layer](https://martinfowler.com/eaaCatalog/serviceLayer.html) gives both inputs a place to call. This is possible in a layered architecture. In HexaStock’s [layered version](TRACE-A-SALE-IN-BOTH-VERSIONS.md), the controller already delegates to a service and the JPA entities themselves enforce the sale rules. Both versions use a rich domain model. Both support Domain-Driven Design. Evans describes [layered architecture as a way to isolate the domain](https://www.domainlanguage.com/wp-content/uploads/2016/05/DDD_Reference_2015-03.pdf#page=17). Putting JPA annotations on those entities keeps the rules there but introduces a dependency on mapping types.

Compare the shortcut with the two versions you can inspect in this repository.

| Design | What can HTTP and Kafka call? | What does the workflow depend on for storage? |
|---|---|---|
| Proposed shortcut | Only the HTTP controller exposes the workflow. | Spring Data JPA repositories and entity mappings |
| Layered teaching branch | A shared application service | Spring Data JPA repositories and managed entities |
| Hexagonal `main` | `PortfolioStockOperationsUseCase.sellStock` | `PortfolioPort` and `TransactionPort` |

**Who defines the storage contract?** On `main`, the application specifies the operations it needs. Each persistence adapter implements those interfaces. This is dependency inversion. A layered application can use it too.

Consider two different changes to storage.

* **MySQL to PostgreSQL.** Spring Data JPA can work with either. The repository API might stay the same. You would still need to configure the driver and verify mappings, schema and locking on PostgreSQL. HexaStock tests its JPA adapter on MySQL.
* **JPA to MongoDB.** HexaStock’s `mongodb` profile disables JPA repositories. Spring could not construct a controller that required `JpaPortfolioSpringDataRepository`. On `main` the selected adapter supplies the persistence operations, so the controller and the sale workflow stay the same.

[Cockburn’s ports and adapters](https://alistair.cockburn.us/hexagonal-architecture) let different technologies drive the same application or provide a capability it needs. In HexaStock, rule 5 enforces our particular Java package convention.

If all you need is a second way to submit orders, extracting a service may be enough. In HexaStock, two different persistence technologies must also honor the same sale contract. That gives the ports and the extra mapping code a concrete job.

### Try the workflow without HTTP or a database

Open [`PortfolioStockOperationsServiceTest`](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/service/PortfolioStockOperationsServiceTest.java). In IntelliJ IDEA, expand the nested class `SellStock` and click the Run icon next to `portCallSequence()`. The `BuyStock` class has a method with the same name. To run the whole test class from the repository root, use the following command. In Windows PowerShell, replace `./mvnw` with `.\mvnw.cmd` throughout this lesson.

```bash
./mvnw test -Dtest=PortfolioStockOperationsServiceTest
```

Find the four `inOrder.verify` calls. The test uses a real portfolio and Mockito doubles to check that the service **loads, quotes, saves and records**, in that order. It cannot prove that a database commits both writes together. That requires an integration test.

You can also mock a Spring Data repository and test a controller or a layered service without a database. The difference is what the test needs to know. With the shortcut, the workflow has no entry point of its own outside the controller. With a separate service, you can call it directly. With application-defined ports, the test can also avoid JPA types.

### Which dependency does the build reject?

In HexaStock, an inbound adapter such as the controller calls a use-case interface in `application.port.in`. The diagram shows what happens if the controller also takes a direct dependency on the JPA repository.

![Java compiles the shortcut; Rule 5 rejects it](../../.gitbook/assets/guard-the-boundaries.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/guard-the-boundaries.svg)

The controller and repository share a Maven module, and the repository interface is public. Java can compile the field. Rule 5 in `ArchitectureRules` checks which packages the inbound adapter depends on.

```java
// Shortened: the real rule also explains itself with .because(...)
// ROOT is "io.github.alfredorueda.hexastock", so library packages never count.
static final ArchRule RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES =
        noClasses().that().resideInAPackage(ROOT + "..adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + "..adapter.out..",
                        ROOT + "..application.port.out..",
                        ROOT + "..application.service..")
                .as("Rule 5: inbound adapters call use cases (port.in), never services or persistence");
```

The rule checks only the HexaStock packages listed above. A direct dependency on a library type such as `EntityManager` would escape this particular check.

## 3. Guided activity: break it, watch it fail, fix it

1. In IntelliJ IDEA, run **05 - Architecture rules**. Use the same configuration each time this exercise asks you to run the rules. From a terminal, run the following command.

   ```bash
   ./mvnw test -Dgroups=architecture
   ```

   **Expected:** `Failures: 0` and `BUILD SUCCESS`.

2. Open `src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioRestController.java`. Add this field below the class line:

   ```java
   private io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.springdatarepository
           .JpaPortfolioSpringDataRepository shortcut;
   ```

   Leave the field unused. ArchUnit can see the dependency from the field's type alone. You do not need to inject the repository or start Spring.

3. Compile the project with **Build → Build Project** in IntelliJ IDEA or `./mvnw compile` in a terminal. The field compiles.

4. Run the architecture rules again. **One failure is expected here.** Look for this message in the output.

   ```text
   Rule 'Rule 5: inbound adapters call use cases (port.in), never services or persistence, ...'
   was violated (1 times):
   Field <...PortfolioRestController.shortcut> has type
   <...jpa.springdatarepository.JpaPortfolioSpringDataRepository>
   ```

5. Remove the field. Run the rules again. **Expected:** `BUILD SUCCESS`.

In CI, the same failure stops a pull request at the "Architecture rules" step.

### Would a port fix the shortcut?

Add the following field to the same controller. Predict the result before you run the rules again.

```java
private io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort shortcut;
```

**Rule 5 still fails.** The new field has no JPA type, but it gives the controller direct access to an outbound port.

Remove the field and check that all the rules pass again.

## 4. Try it

Now cross a boundary **between features**. In `PortfolioStockOperationsService`, add a field of type `FinhubStockPriceAdapter` (from `marketdata.adapter.out.provider`).

1. Run the architecture rules. Three fail. Which ones, and which one guards the boundary between features?
2. What should the service use instead, and why does that keep `portfolio` working with every quote provider?
3. Remove the field and check the build is green again.

## 5. Check your understanding

1. A Kafka consumer receives an order. Why would calling `Portfolio.sell` alone be insufficient?
2. Do you need hexagonal architecture to reuse the workflow or to put business rules in JPA entities?
3. A teammate replaces the controller’s JPA repository with `PortfolioPort`. What have they fixed, and why does rule 5 still fail?
4. Would changing MySQL to PostgreSQL make the original shortcut pass rule 5?
5. What can `SellStock.portCallSequence()` prove that rule 5 cannot?

<details>

<summary>Check your answers</summary>

1. The domain can decide how to sell the shares. The application service coordinates the rest, including the quote and both writes. A consumer can call `PortfolioStockOperationsUseCase.sellStock`.
2. No. A layered application can have a reusable application service and rich JPA entities. The teaching branch demonstrates both.
3. The field no longer refers to JPA, but it still refers to `application.port.out`. HexaStock reserves that port for use by the application. The controller should call `application.port.in`.
4. No. The dependency from `adapter.in` to `adapter.out` survives a change of SQL engine.
5. The test checks the order of calls for a sale. Rule 5 inspects dependencies in compiled classes. It can reject even an unused field, but it cannot tell whether the service saved the portfolio before recording the sale.

In the **Try it** activity, rules 3, 4 and 9 fail. Rule 9 guards the border between features. Use `GetStockPriceUseCase` so the service never depends on a concrete provider.

</details>

## Go further

* [Trace a sale through both versions](TRACE-A-SALE-IN-BOTH-VERSIONS.md) and compare what the two service tests mock.
* [Explore all the rules in the architecture map](../architecture/ARCHITECTURE-MAP.md).
* Some boundaries live in the compiler. `Holding.sell` is package-private, so a call from `PortfolioStockOperationsService` does not compile. Rule 13 limits access to specific public reconstruction methods and constructors. Outside `portfolio.domain`, only portfolio persistence code may use them.
* [Integration and architecture tests](../tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md).
* [ADR-017](../architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md): why one module with feature packages.
* `ArchitectureRulesCatchViolationsTest`: runs most of the rules on broken example classes to prove they catch violations.

Next, [explore dependency inversion in the sale](../tutorial/DEPENDENCY-INVERSION-STOCK-SELLING.md).
