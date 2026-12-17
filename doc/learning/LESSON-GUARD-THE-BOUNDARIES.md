# Lesson: let the build guard the boundaries

**Time:** about 45 minutes. **You need:** JDK 25, the repository cloned, and the [architecture map](../architecture/ARCHITECTURE-MAP.md) open in another tab.

**Learning objective:** explain why a controller should call a use case and not the database, and show that the build rejects the shortcut.

## 1. The problem

Your teammate is in a hurry. To show a portfolio faster, they want `PortfolioRestController` to read the database directly with the Spring Data repository and skip the use case.

It would work. Why is it a bad idea?

* The sale rules live behind the use case. A controller that talks to the database can skip them.
* The controller would only work with MySQL. The MongoDB profile would break.
* Tests of the controller would need a database.

## 2. The minimum you need to know

Inside every feature, dependencies point **towards the core**. The controller (an inbound adapter) may call a use-case interface in `application/port/in`. It may not touch `application/service`, `application/port/out` or anything in `adapter/out`.

![Inside portfolio: adapter.in.web calls application.port.in](../../.gitbook/assets/hexagon-inside-a-feature.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/hexagon-inside-a-feature.svg)

All code is in one Maven module, so Java **will compile** the shortcut. The guard is a test: rule 5 in `ArchitectureRules`.

```java
// Shortened: the real rule also explains itself with .because(...)
static final ArchRule RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES =
        noClasses().that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.out..", "..application.port.out..", "..application.service..")
                .as("Rule 5: inbound adapters call use cases (port.in), never services or persistence");
```

## 3. Guided activity: break it, watch it fail, fix it

1. Run the architecture rules. They pass.

   ```bash
   ./mvnw test -Dgroups=architecture
   ```

   **Expected:** `Tests run: 33, Failures: 0` and `BUILD SUCCESS`.

2. Open `src/main/java/cat/gencat/agaur/hexastock/portfolio/adapter/in/web/PortfolioRestController.java`. Add the shortcut field just below the class line:

   ```java
   private cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.jpa.springdatarepository
           .JpaPortfolioSpringDataRepository shortcut;
   ```

3. Compile only: `./mvnw compile`. **Expected:** `BUILD SUCCESS`. The compiler does not object.

4. Run the architecture rules again. **Expected:** `BUILD FAILURE` and a message like this:

   ```text
   Rule 'Rule 5: inbound adapters call use cases (port.in), never services or persistence, ...'
   was violated (1 times):
   Field <...PortfolioRestController.shortcut> has type
   <...jpa.springdatarepository.JpaPortfolioSpringDataRepository>
   ```

5. Remove the field. Run the rules again. **Expected:** `BUILD SUCCESS`.

In CI, the same failure stops a pull request at the "Architecture rules" step.

## 4. Exercise

Now try a border **between features**. In `PortfolioStockOperationsService`, add a field of type `FinhubStockPriceAdapter` (from `marketdata.adapter.out.provider`).

1. Three rules fail. Write down their numbers. Which one is about the border between features?
2. What should the service use instead, and why does that keep `portfolio` working with every quote provider?
3. Remove the field and check that the build is green again.

## 5. Check your understanding

1. Does the shortcut in step 2 compile? Why?
2. Name the package a controller is allowed to call.
3. ArchUnit reads compiled classes. Give one kind of dependency it cannot see.

**Answers:** (1) Yes: all code shares one classpath. Only the test run rejects it. (2) `application.port.in`, the use-case interfaces. (3) Reflection, or a class name written in a string. Exercise: rules 3 and 4 (the application layer must not know adapters or frameworks) and rule 9 (the border between features). Use `GetStockPriceUseCase`, so the service never depends on a concrete provider.

## Go further

* [Architecture map](../architecture/ARCHITECTURE-MAP.md): all twelve rules.
* [Integration and architecture tests](../tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md).
* [ADR-017](../architecture/adr/ADR-017-feature-first-packages-in-one-maven-module.md): why one module and feature packages.
* `ArchitectureRulesCatchViolationsTest`: how the project proves its own rules fail.
