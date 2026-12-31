# ADR-005: Expose functionality via REST API with RFC 7807 error responses

## Status

Accepted. The title retains the original RFC number. [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) now defines Problem Details.

## Context

The system needs an external interface for clients to manage portfolios, execute trades, and query data. The interface must be documented, testable, and decoupled from domain internals. Error responses must carry structured, machine-readable information to enable client-side handling.

## Decision

> **Update (issue #50):** The single `ExceptionHandlingAdvice` was split into three handlers: one for `portfolio`, one for `marketdata` and one for `shared` (see Repository evidence). Titles and status codes did not change. Spring Framework 7 also stopped writing `"type": "about:blank"` in problem responses. RFC 9457, which replaced RFC 7807, says that a missing `type` means `about:blank`, so clients see the same meaning. See [ADR-018](ADR-018-java-25-and-spring-boot-4.md).
>
> **Update (ADR-019):** The feature `identity` adds a third controller, `AuthRestController` (`/api/auth`), and a fourth handler. `SecurityProblems`, in `bootstrap`, answers a request without a valid token with a 401 in the same format. See [ADR-019](ADR-019-users-in-their-own-feature.md).

Expose all functionality via a REST API implemented as a primary (driving) adapter. Use Problem Detail (`ProblemDetail`, historically described here through RFC 7807) for the exceptions mapped by the exception handlers. Maintain a separate DTO layer in the adapter to decouple HTTP representations from domain objects.

Key design decisions within the API:

- One controller per feature: `PortfolioRestController` (`/api/portfolios`), `StockRestController` (`/api/stocks`) and `AuthRestController` (`/api/auth`).
- Controllers invoke application operations through input ports. They also use types such as `Ticker` to translate requests. They do not refer to concrete application services.
- Resource creation (portfolio) returns HTTP 201 with a `Location` header.
- One `@ControllerAdvice` per feature, plus one for the `shared` package, maps exceptions to HTTP status codes. Each handler sits in the `adapter.in.web` package of the code that owns its exceptions.
- API documentation is auto-generated via SpringDoc OpenAPI and served at `/swagger-ui.html`.

## Alternatives considered

- **GraphQL:** Would provide flexible querying but adds complexity for a CRUD-oriented domain. Standard alternative, not discussed in the repository.
- **gRPC:** Would provide efficient binary communication but is less accessible for educational use and browser-based tooling. Standard alternative.
- **OpenAPI code generation (contract-first):** Generate controller interfaces from `openapi.yaml`. The project currently uses an implementation-first approach with `openapi.yaml` as a reverse-engineered specification. Standard alternative.

## Consequences

**Positive:**
- We can exercise the HTTP API with Swagger UI, curl, REST Assured and the IntelliJ HTTP client.
- The exception handlers return structured fields such as `title`, `detail` and `status`. See the [error contract](../../api/ERRORS.md) for the distinction between our titles and the recommendation in RFC 9457.
- DTOs let us choose the public fields independently of the domain object layout. We still have to review what the mappers expose.
- Input port dependency ensures the controller is testable by substituting port implementations.

**Negative:**
- DTO-to-domain mapping adds boilerplate.
- The `openapi.yaml` must be manually kept in sync with controller changes. `OpenApiContractTest` fails when a path or a response code differs; it does not compare the bodies.

## Repository evidence

- `PortfolioRestController.java`: `@RestController`, constructor injects `*UseCase` interfaces
- `StockRestController.java`: `@RestController` for stock price lookup
- `AuthRestController.java`: `@RestController` for accounts and sessions
- Four `@ControllerAdvice` classes map the known exceptions to `ProblemDetail` responses ([complete list](../../api/ERRORS.md#handled-application-exceptions)):
  - [`PortfolioExceptionHandler`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/PortfolioExceptionHandler.java): 400, 404 and 409
  - [`MarketDataExceptionHandler`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/in/web/MarketDataExceptionHandler.java): 400, 501 and 503
  - [`IdentityExceptionHandler`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/identity/adapter/in/web/IdentityExceptionHandler.java): 400, 401 and 409
  - [`SharedExceptionHandler`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/shared/adapter/in/web/SharedExceptionHandler.java): 400
- Root `pom.xml`: `spring-boot-starter-webmvc`, `springdoc-openapi-starter-webmvc-ui`
- `application.properties`: `springdoc.api-docs.path=/api-docs`, `springdoc.swagger-ui.path=/swagger-ui.html`
- `doc/openapi.yaml`: Maintained API description with a `ProblemDetail` schema. It is not generated from the controllers; `OpenApiContractTest` compares its paths and response codes with the generated `/api-docs`
- DTOs in `portfolio.adapter.in.web` (`CreatePortfolioDTO`, `PurchaseDTO`, `SaleResponseDTO`, etc.) and `marketdata.adapter.in.web` (`StockPriceDTO`)
- `doc/calls.http`: Pre-built HTTP requests for manual API testing
- Integration tests: REST-Assured assertions verifying status codes, `ProblemDetail` fields (`title`, `status`, `detail`)

## Relation to other specifications

- **Gherkin:** Gherkin scenarios reference HTTP status codes and response fields (e.g. "I receive 400 Bad Request with ProblemDetail"). The REST adapter implements these behaviors.
- **OpenAPI:** `doc/openapi.yaml` specifies paths, schemas and documented responses. Test the response bodies separately.
- **PlantUML:** Sequence diagrams (e.g. `sell-http-to-port.puml`) trace HTTP requests through the REST adapter to the application port.
