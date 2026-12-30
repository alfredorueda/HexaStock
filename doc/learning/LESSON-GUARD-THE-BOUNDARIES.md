# Lesson: let the build guard the boundaries

**Time:** about 45 minutes. **You need:** JDK 25, the repository cloned, and the [architecture map](../architecture/ARCHITECTURE-MAP.md) open in another tab.

**Goal:** explain why a controller calls a use case and not the database, and watch the build reject the shortcut.

## 1. The problem

Alice owns a portfolio. Bob signs in with his own account and submits a valid sell order using Alice’s portfolio ID. What stops him from selling Alice's shares?

`PortfolioRestController` passes the signed-in user's ID and the portfolio ID to `PortfolioStockOperationsUseCase.sellStock`. The service checks ownership through `OwnedPortfolios.load` before it asks for a price or calls `Portfolio.sell`. Bob gets the same `404` he would get for an unknown portfolio.

Now suppose a teammate wants to skip the use case and inject `JpaPortfolioSpringDataRepository` into the controller. A call to `findById(id)` alone would find Alice's portfolio without checking who is asking. The new path would need its own ownership check.

**What would the controller depend on?** Compare two changes.

* **MySQL to PostgreSQL.** Both can work with Spring Data JPA and Hibernate. HexaStock ships with MySQL for its `jpa` profile. A switch would require a PostgreSQL driver, configuration and testing, but the controller could keep calling the same JPA repository.
* **JPA to Spring Data MongoDB.** HexaStock's `mongodb` profile disables JPA repositories. If the controller required that JPA repository in its constructor, Spring could not create the controller. With the use case in place, the service uses `PortfolioPort` and each profile supplies its own adapter.

You can test either controller without a database. `PortfolioRestControllerTest` mocks the use cases. With the shortcut, the test would also have to know about the JPA repository and its entities.

## 2. The minimum you need to know

Inside every feature, dependencies point **towards the core**. The controller (an inbound adapter) may call a use-case interface in `application/port/in`.

![Java compiles the shortcut; Rule 5 rejects it](../../.gitbook/assets/guard-the-boundaries.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/guard-the-boundaries.svg)

All code is in one Maven module, so Java **will compile** the shortcut. The guard is a test: rule 5 in `ArchitectureRules`.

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

Rule 5 only knows HexaStock's own packages. It does not see a controller that opens the database itself with a library class, such as `EntityManager`; a reviewer has to catch that.

## 3. Guided activity: break it, watch it fail, fix it

1. Run the architecture rules. They pass.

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

3. Compile only: `./mvnw compile`. **Expected:** `BUILD SUCCESS`.

4. Run the architecture rules again. **Expected:** `BUILD FAILURE` and a message like this:

   ```text
   Rule 'Rule 5: inbound adapters call use cases (port.in), never services or persistence, ...'
   was violated (1 times):
   Field <...PortfolioRestController.shortcut> has type
   <...jpa.springdatarepository.JpaPortfolioSpringDataRepository>
   ```

5. Remove the field. Run the rules again. **Expected:** `BUILD SUCCESS`.

In CI, the same failure stops a pull request at the "Architecture rules" step.

## 4. Try it

Now try a border **between features**. In `PortfolioStockOperationsService`, add a field of type `FinhubStockPriceAdapter` (from `marketdata.adapter.out.provider`).

1. Three rules fail. Which ones, and which is about the border between features?
2. What should the service use instead, and why does that keep `portfolio` working with every quote provider?
3. Remove the field and check the build is green again.

## 5. Check your understanding

1. Does the shortcut in step 2 compile? Why?
2. Name the package a controller is allowed to call.
3. ArchUnit reads compiled classes. Give one kind of dependency it cannot see.
4. Would switching from MySQL to PostgreSQL make the shortcut pass rule 5? Why?

<details>

<summary>Check your answers</summary>

1. Yes. All code shares one classpath. The architecture test rejects the shortcut when it runs.
2. The use-case interfaces live in `application.port.in`.
3. A class name passed to reflection as a string, for example.
4. No. The controller in `adapter.in` would still depend on a repository in `adapter.out`. Rule 5 checks that dependency regardless of which database you use.

In the **Try it** activity, rules 3, 4 and 9 fail. Rule 9 guards the border between features. Use `GetStockPriceUseCase` so the service never depends on a concrete provider.

</details>

## Go further

* [Architecture map](../architecture/ARCHITECTURE-MAP.md): all the rules.
* Some boundaries live in the compiler. `Holding.sell` is package-private, so a call from `PortfolioStockOperationsService` does not compile. Rule 13 guards what the compiler cannot reach: only the persistence adapters rebuild a stored portfolio.
* [Integration and architecture tests](../tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md).
* [ADR-017](../architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md): why one module with feature packages.
* `ArchitectureRulesCatchViolationsTest`: runs most of the rules on broken example classes to prove they catch violations.

Next: [the sell-stock learning path](../tutorial/sellStocks/SELL-STOCK-TUTORIAL.md).
