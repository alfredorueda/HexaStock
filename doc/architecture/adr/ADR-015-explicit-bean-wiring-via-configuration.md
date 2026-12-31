# ADR-015: Wire application services explicitly via @Configuration beans

## Status

Accepted

## Context

This decision compares two ways of registering beans in Spring Boot, annotation-based auto-discovery (e.g. `@Service`, `@Component` on classes in scanned packages) or explicit `@Bean` methods in a `@Configuration` class. The choice affects how tightly application services are coupled to the Spring framework and how visible the wiring is to developers.

For a hexagonal architecture project, keeping application services free of Spring annotations strengthens the boundary between the application layer and the framework.

## Decision

> **Update (issue #50):** `SpringAppConfig` now lives in the `bootstrap` package of the single Maven module. It also wires the features together: portfolio services receive market data's use cases, such as `GetStockPriceUseCase`, not its outbound ports. See [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md).

Wire all application services via explicit `@Bean` methods in `SpringAppConfig.java` (the composition root in the `bootstrap` package). Application service classes carry no Spring annotations (`@Service`, `@Component`, etc.).

The configuration receives `PortfolioPort`, `TransactionPort` and `StockPriceProviderPort` through its constructor, and the other ports as parameters of the bean methods. One bean method illustrates the wiring:

```java
@Bean
PortfolioStockOperationsUseCase getPortfolioStockOperationsUseCase() {
    return new PortfolioStockOperationsService(portfolioPort, getStockPriceUseCase(), transactionPort);
}
```

Ten bean methods expose use cases; two more supply `HoldingPerformanceCalculator` and the `Clock`.

## Alternatives considered

- **`@Service` on application service classes:** Simpler, fewer files, Spring convention. But it couples application services to Spring, and ArchUnit rule 3 forbids Spring classes in the application layer. Standard approach in most Spring Boot projects.
- **JSR 330 `@Inject` / `@Named`:** Framework-neutral annotations. Still adds a dependency (`jakarta.inject`) to the application layer. Standard alternative.
- **Manual `new` construction in `main()`:** Maximum explicitness but loses Spring's lifecycle management and integration with other auto-configured beans. Standard alternative for non-Spring projects.

## Consequences

**Positive:**
- Application services use Jakarta `@Transactional`; selected methods also carry the project’s `@RetryOnWriteConflict`. They do not carry Spring `@Service` or `@Component`.
- The application packages use no Spring classes. ArchUnit rule 3 checks this: the only framework package allowed there is `jakarta.transaction`. Transactional demarcation uses the standard Jakarta annotation; Spring recognizes it at runtime.
- Wiring is visible in one place (`SpringAppConfig.java`), making the composition root explicit.
- Application services can be unit-tested without a Spring context: just instantiate with mock ports.

**Negative:**
- Adding a new service requires editing `SpringAppConfig.java` in addition to creating the service class.
- New contributors unfamiliar with this pattern may look for `@Service` annotations and be confused by their absence.

## Repository evidence

- [`src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SpringAppConfig.java): 10 `@Bean` methods wiring use cases to service implementations (plus one for `HoldingPerformanceCalculator` and one for `Clock`)
- `PortfolioLifecycleService.java`: annotated `@Transactional`, no `@Service` annotation
- `CashManagementService.java`: annotated `@Transactional`, no `@Service` annotation
- `PortfolioStockOperationsService.java`: annotated `@Transactional`, no `@Service` annotation
- Root `pom.xml`: one module, so Spring is on the classpath of every package. `HexagonalArchitectureTest` (rule 3) keeps it out of the application layer.
- `CONTRIBUTING.md`: places object assembly in the `bootstrap` package (`SpringAppConfig`)

## Relation to other specifications

- **Gherkin:** Not directly related. The wiring mechanism is invisible to behavioral specifications.
- **OpenAPI:** Not directly related.
- **PlantUML:** Architecture diagrams show ports wired to adapters. `SpringAppConfig.java` is the physical manifestation of this wiring. This ADR explains the mechanism behind the wiring shown in diagrams.
